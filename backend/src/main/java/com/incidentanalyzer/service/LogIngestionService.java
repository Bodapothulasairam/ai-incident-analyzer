package com.incidentanalyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidentanalyzer.model.Incident;
import com.incidentanalyzer.model.LogEntry;
import com.incidentanalyzer.repository.IncidentRepository;
import com.incidentanalyzer.repository.LogEntryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;

@Service
@Slf4j
public class LogIngestionService {
    private final LogEntryRepository logEntryRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentCorrelationService correlationService;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final boolean useKafka;

    // Common log timestamp patterns
    private static final List<DateTimeFormatter> TIMESTAMP_FORMATTERS = Arrays.asList(
        DateTimeFormatter.ISO_INSTANT,
        DateTimeFormatter.ISO_DATE_TIME,
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")
    );

    public LogIngestionService(
            LogEntryRepository logEntryRepository,
            IncidentRepository incidentRepository,
            IncidentCorrelationService correlationService,
            ObjectMapper objectMapper,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${spring.kafka.bootstrap-servers:}") String kafkaBootstrapServers) {
        this.logEntryRepository = logEntryRepository;
        this.incidentRepository = incidentRepository;
        this.correlationService = correlationService;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.useKafka = kafkaBootstrapServers != null && !kafkaBootstrapServers.isEmpty();
    }

    @Transactional
    public List<LogEntry> ingestLogs(String logsText, String format) {
        List<LogEntry> entries = new ArrayList<>();
        
        try {
            if ("json".equalsIgnoreCase(format)) {
                entries = parseJsonLogs(logsText);
            } else {
                entries = parseTextLogs(logsText);
            }

            // Save logs
            entries = logEntryRepository.saveAll(entries);

            // Publish to Kafka if configured
            if (useKafka) {
                entries.forEach(log -> {
                    try {
                        kafkaTemplate.send("log-entries", log);
                    } catch (Exception e) {
                        log.error("Error publishing log to Kafka", e);
                    }
                });
            }

            // Correlate logs into incidents
            correlationService.correlateLogs(entries);

            log.info("Ingested {} log entries", entries.size());
            return entries;
        } catch (Exception e) {
            log.error("Error ingesting logs", e);
            throw new RuntimeException("Failed to ingest logs: " + e.getMessage(), e);
        }
    }

    private List<LogEntry> parseJsonLogs(String jsonText) throws Exception {
        List<LogEntry> entries = new ArrayList<>();
        JsonNode root = objectMapper.readTree(jsonText);

        if (root.isArray()) {
            for (JsonNode node : root) {
                entries.add(parseJsonLogEntry(node));
            }
        } else {
            entries.add(parseJsonLogEntry(root));
        }

        return entries;
    }

    private LogEntry parseJsonLogEntry(JsonNode node) {
        LogEntry.LogEntryBuilder builder = LogEntry.builder();

        // Parse timestamp
        Instant timestamp = parseTimestamp(
            node.has("timestamp") ? node.get("timestamp").asText() :
            node.has("time") ? node.get("time").asText() :
            node.has("@timestamp") ? node.get("@timestamp").asText() : null
        );
        builder.timestamp(timestamp != null ? timestamp : Instant.now());

        // Parse service name
        String serviceName = node.has("service") ? node.get("service").asText() :
                           node.has("serviceName") ? node.get("serviceName").asText() :
                           node.has("service_name") ? node.get("service_name").asText() :
                           "unknown";
        builder.serviceName(serviceName);

        // Parse log level
        String logLevel = node.has("level") ? node.get("level").asText() :
                         node.has("logLevel") ? node.get("logLevel").asText() :
                         node.has("severity") ? node.get("severity").asText() :
                         "INFO";
        builder.logLevel(logLevel.toUpperCase());

        // Parse message
        String message = node.has("message") ? node.get("message").asText() :
                        node.has("msg") ? node.get("msg").asText() :
                        node.toString();
        builder.message(message);

        // Parse stack trace
        if (node.has("stackTrace") || node.has("stack_trace")) {
            builder.stackTrace(node.has("stackTrace") ? 
                node.get("stackTrace").asText() : 
                node.get("stack_trace").asText());
        }

        // Parse error type
        if (node.has("errorType") || node.has("error_type") || node.has("exception")) {
            String errorType = node.has("errorType") ? node.get("errorType").asText() :
                              node.has("error_type") ? node.get("error_type").asText() :
                              node.get("exception").asText();
            builder.errorType(errorType);
        }

        // Parse correlation/trace IDs
        if (node.has("correlationId") || node.has("correlation_id")) {
            builder.correlationId(node.has("correlationId") ? 
                node.get("correlationId").asText() : 
                node.get("correlation_id").asText());
        }
        if (node.has("traceId") || node.has("trace_id")) {
            builder.traceId(node.has("traceId") ? 
                node.get("traceId").asText() : 
                node.get("trace_id").asText());
        }
        if (node.has("spanId") || node.has("span_id")) {
            builder.spanId(node.has("spanId") ? 
                node.get("spanId").asText() : 
                node.get("span_id").asText());
        }

        // Store remaining fields as metadata
        Map<String, Object> metadata = new HashMap<>();
        node.fields().forEachRemaining(entry -> {
            String key = entry.getKey();
            if (!Arrays.asList("timestamp", "time", "@timestamp", "service", "serviceName", 
                             "service_name", "level", "logLevel", "severity", "message", 
                             "msg", "stackTrace", "stack_trace", "errorType", "error_type", 
                             "exception", "correlationId", "correlation_id", "traceId", 
                             "trace_id", "spanId", "span_id").contains(key)) {
                metadata.put(key, entry.getValue().asText());
            }
        });
        if (!metadata.isEmpty()) {
            try {
                builder.metadata(objectMapper.writeValueAsString(metadata));
            } catch (Exception e) {
                log.warn("Error serializing metadata", e);
            }
        }

        return builder.build();
    }

    private List<LogEntry> parseTextLogs(String text) {
        List<LogEntry> entries = new ArrayList<>();
        String[] lines = text.split("\n");

        // Common log patterns
        Pattern logPattern = Pattern.compile(
            "^(\\d{4}-\\d{2}-\\d{2}[T\\s]\\d{2}:\\d{2}:\\d{2}[.\\d]*[Z]?)\\s+" +
            "\\[(?<level>\\w+)\\]\\s+" +
            "(?<service>\\w+)\\s*:\\s*(?<message>.*)$"
        );

        for (String line : lines) {
            if (line.trim().isEmpty()) continue;

            LogEntry.LogEntryBuilder builder = LogEntry.builder();
            
            // Try to parse structured log
            java.util.regex.Matcher matcher = logPattern.matcher(line);
            if (matcher.matches()) {
                Instant timestamp = parseTimestamp(matcher.group(1));
                builder.timestamp(timestamp != null ? timestamp : Instant.now());
                builder.logLevel(matcher.group("level").toUpperCase());
                builder.serviceName(matcher.group("service"));
                builder.message(matcher.group("message"));
            } else {
                // Fallback: treat entire line as message
                builder.timestamp(Instant.now());
                builder.logLevel("INFO");
                builder.serviceName("unknown");
                builder.message(line);
            }

            entries.add(builder.build());
        }

        return entries;
    }

    private Instant parseTimestamp(String timestampStr) {
        if (timestampStr == null || timestampStr.isEmpty()) {
            return null;
        }

        for (DateTimeFormatter formatter : TIMESTAMP_FORMATTERS) {
            try {
                return Instant.from(formatter.parse(timestampStr));
            } catch (DateTimeParseException e) {
                // Try next formatter
            }
        }

        // Try parsing as epoch milliseconds
        try {
            long epochMs = Long.parseLong(timestampStr);
            return Instant.ofEpochMilli(epochMs);
        } catch (NumberFormatException e) {
            log.warn("Could not parse timestamp: {}", timestampStr);
            return null;
        }
    }
}

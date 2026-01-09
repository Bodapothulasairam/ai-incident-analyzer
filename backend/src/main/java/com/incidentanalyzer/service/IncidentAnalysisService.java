package com.incidentanalyzer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidentanalyzer.ai.OpenAIService;
import com.incidentanalyzer.model.Incident;
import com.incidentanalyzer.model.LogEntry;
import com.incidentanalyzer.repository.IncidentRepository;
import com.incidentanalyzer.repository.LogEntryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class IncidentAnalysisService {
    private final LogEntryRepository logEntryRepository;
    private final IncidentRepository incidentRepository;
    private final OpenAIService openAIService;
    private final ObjectMapper objectMapper;
    private final int correlationWindowSeconds;

    public IncidentAnalysisService(
            LogEntryRepository logEntryRepository,
            IncidentRepository incidentRepository,
            OpenAIService openAIService,
            ObjectMapper objectMapper,
            @Value("${incident.analysis.correlation-window-seconds:300}") int correlationWindowSeconds) {
        this.logEntryRepository = logEntryRepository;
        this.incidentRepository = incidentRepository;
        this.openAIService = openAIService;
        this.objectMapper = objectMapper;
        this.correlationWindowSeconds = correlationWindowSeconds;
    }

    @Async
    @Transactional
    public void analyzeIncident(Long incidentId) {
        try {
            Incident incident = incidentRepository.findById(incidentId)
                    .orElseThrow(() -> new RuntimeException("Incident not found: " + incidentId));

            incident.setStatus(Incident.IncidentStatus.ANALYZING);
            incidentRepository.save(incident);

            List<LogEntry> logs = logEntryRepository.findByIncidentId(incidentId);
            if (logs.isEmpty()) {
                log.warn("No logs found for incident {}", incidentId);
                return;
            }

            // Group logs by timeline
            Map<String, List<LogEntry>> logsByService = logs.stream()
                    .collect(Collectors.groupingBy(LogEntry::getServiceName));

            // Generate embeddings for log clustering
            generateEmbeddingsForLogs(logs);

            // Analyze root cause
            String rootCauseAnalysis = performRootCauseAnalysis(logs, logsByService);
            incident.setRootCauseAnalysis(rootCauseAnalysis);

            // Identify root cause service
            String rootCauseService = identifyRootCauseService(logs, logsByService);
            incident.setRootCauseService(rootCauseService);

            // Build error propagation chain
            String propagationChain = buildErrorPropagationChain(logs, rootCauseService);
            incident.setErrorPropagationChain(propagationChain);

            // Detect failure patterns
            String failurePatterns = detectFailurePatterns(logs);
            incident.setFailurePatterns(failurePatterns);

            // Generate executive summary
            String executiveSummary = generateExecutiveSummary(incident, logs);
            incident.setExecutiveSummary(executiveSummary);

            // Generate recommendations
            String recommendations = generateRecommendations(incident, logs);
            incident.setRecommendations(recommendations);

            // Generate runbook steps
            String runbookSteps = generateRunbookSteps(incident, logs);
            incident.setRunbookSteps(runbookSteps);

            // Determine severity
            incident.setSeverity(determineSeverity(logs));

            // Set affected services
            Set<String> affectedServices = logsByService.keySet();
            try {
                incident.setAffectedServices(objectMapper.writeValueAsString(new ArrayList<>(affectedServices)));
            } catch (Exception e) {
                log.error("Error serializing affected services", e);
            }

            incident.setLogCount(logs.size());
            incident.setStatus(Incident.IncidentStatus.RESOLVED);
            incidentRepository.save(incident);

            log.info("Completed analysis for incident {}", incidentId);
        } catch (Exception e) {
            log.error("Error analyzing incident {}", incidentId, e);
            incidentRepository.findById(incidentId).ifPresent(incident -> {
                incident.setStatus(Incident.IncidentStatus.DETECTED);
                incidentRepository.save(incident);
            });
        }
    }

    private void generateEmbeddingsForLogs(List<LogEntry> logs) {
        // Batch process embeddings
        int batchSize = 100;
        for (int i = 0; i < logs.size(); i += batchSize) {
            List<LogEntry> batch = logs.subList(i, Math.min(i + batchSize, logs.size()));
            batch.parallelStream().forEach(log -> {
                try {
                    String text = log.getMessage() + " " + (log.getStackTrace() != null ? log.getStackTrace() : "");
                    List<Double> embedding = openAIService.generateEmbedding(text);
                    log.setEmbeddingVector(objectMapper.writeValueAsString(embedding));
                    logEntryRepository.save(log);
                } catch (Exception e) {
                    log.error("Error generating embedding for log {}", log.getId(), e);
                }
            });
        }
    }

    private String performRootCauseAnalysis(List<LogEntry> logs, Map<String, List<LogEntry>> logsByService) {
        String systemPrompt = "You are an expert SRE analyzing production incidents. " +
                "Analyze the logs and identify the root cause. Be specific and technical.";

        StringBuilder userPrompt = new StringBuilder("Analyze these production logs to identify the root cause:\n\n");
        userPrompt.append("Services involved: ").append(String.join(", ", logsByService.keySet())).append("\n\n");
        
        // Include first and last few logs from each service
        logsByService.forEach((service, serviceLogs) -> {
            userPrompt.append("\n=== ").append(service).append(" ===\n");
            int count = Math.min(5, serviceLogs.size());
            for (int i = 0; i < count; i++) {
                LogEntry entry = serviceLogs.get(i);
                userPrompt.append(String.format("[%s] %s: %s\n", 
                    entry.getTimestamp(), entry.getLogLevel(), entry.getMessage()));
            }
            if (serviceLogs.size() > 5) {
                userPrompt.append("... (").append(serviceLogs.size() - 5).append(" more logs)\n");
            }
        });

        try {
            return openAIService.generateAnalysis(systemPrompt, userPrompt.toString());
        } catch (Exception e) {
            log.error("Error performing root cause analysis", e);
            return "Error during analysis: " + e.getMessage();
        }
    }

    private String identifyRootCauseService(List<LogEntry> logs, Map<String, List<LogEntry>> logsByService) {
        // Find the service with the earliest error
        Optional<LogEntry> earliestError = logs.stream()
                .filter(l -> "ERROR".equals(l.getLogLevel()))
                .min(Comparator.comparing(LogEntry::getTimestamp));

        if (earliestError.isPresent()) {
            return earliestError.get().getServiceName();
        }

        // Fallback: service with most errors
        return logsByService.entrySet().stream()
                .max(Comparator.comparing(e -> e.getValue().stream()
                        .filter(l -> "ERROR".equals(l.getLogLevel()))
                        .count()))
                .map(Map.Entry::getKey)
                .orElse("UNKNOWN");
    }

    private String buildErrorPropagationChain(List<LogEntry> logs, String rootCauseService) {
        // Build timeline of errors across services
        List<Map<String, Object>> chain = new ArrayList<>();
        
        logs.stream()
                .filter(l -> "ERROR".equals(l.getLogLevel()))
                .sorted(Comparator.comparing(LogEntry::getTimestamp))
                .forEach(log -> {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("service", log.getServiceName());
                    entry.put("timestamp", log.getTimestamp().toString());
                    entry.put("error", log.getErrorType());
                    entry.put("message", log.getMessage());
                    chain.add(entry);
                });

        try {
            return objectMapper.writeValueAsString(chain);
        } catch (Exception e) {
            log.error("Error building propagation chain", e);
            return "[]";
        }
    }

    private String detectFailurePatterns(List<LogEntry> logs) {
        String systemPrompt = "You are an expert at detecting failure patterns in production systems. " +
                "Identify patterns like timeouts, memory leaks, configuration issues, cascading failures, etc.";

        StringBuilder userPrompt = new StringBuilder("Analyze these logs for failure patterns:\n\n");
        logs.stream()
                .filter(l -> "ERROR".equals(l.getLogLevel()) || "WARN".equals(l.getLogLevel()))
                .limit(50)
                .forEach(log -> {
                    userPrompt.append(String.format("[%s] %s: %s\n",
                        log.getTimestamp(), log.getServiceName(), log.getMessage()));
                });

        try {
            String analysis = openAIService.generateAnalysis(systemPrompt, userPrompt.toString());
            // Parse and structure the response
            List<Map<String, String>> patterns = new ArrayList<>();
            // Simple parsing - in production, use structured output
            patterns.add(Map.of("pattern", "Detected", "description", analysis));
            return objectMapper.writeValueAsString(patterns);
        } catch (Exception e) {
            log.error("Error detecting failure patterns", e);
            return "[]";
        }
    }

    private String generateExecutiveSummary(Incident incident, List<LogEntry> logs) {
        String systemPrompt = "You are a CTO writing an executive summary of a production incident. " +
                "Be concise, clear, and business-focused. Include impact and resolution status.";

        String userPrompt = String.format(
                "Write an executive summary for this incident:\n" +
                "Start Time: %s\n" +
                "Affected Services: %d\n" +
                "Log Count: %d\n" +
                "Root Cause Service: %s\n" +
                "Key Errors: %s",
                incident.getStartTime(),
                incident.getAffectedServices() != null ? 
                    incident.getAffectedServices().split(",").length : 0,
                logs.size(),
                incident.getRootCauseService(),
                logs.stream()
                    .filter(l -> "ERROR".equals(l.getLogLevel()))
                    .limit(3)
                    .map(LogEntry::getMessage)
                    .collect(Collectors.joining("; "))
        );

        try {
            return openAIService.generateAnalysis(systemPrompt, userPrompt);
        } catch (Exception e) {
            log.error("Error generating executive summary", e);
            return "Executive summary generation failed: " + e.getMessage();
        }
    }

    private String generateRecommendations(Incident incident, List<LogEntry> logs) {
        String systemPrompt = "You are an SRE providing preventive recommendations. " +
                "Be specific and actionable. Focus on preventing recurrence.";

        String userPrompt = String.format(
                "Based on this incident, provide preventive recommendations:\n" +
                "Root Cause: %s\n" +
                "Failure Patterns: %s\n" +
                "Affected Services: %s",
                incident.getRootCauseAnalysis(),
                incident.getFailurePatterns(),
                incident.getAffectedServices()
        );

        try {
            return openAIService.generateAnalysis(systemPrompt, userPrompt);
        } catch (Exception e) {
            log.error("Error generating recommendations", e);
            return "Recommendation generation failed: " + e.getMessage();
        }
    }

    private String generateRunbookSteps(Incident incident, List<LogEntry> logs) {
        String systemPrompt = "You are creating a runbook for incident response. " +
                "Provide step-by-step instructions in JSON format: [{\"step\": 1, \"action\": \"...\", \"expected\": \"...\"}]";

        String userPrompt = String.format(
                "Create runbook steps for this incident:\n" +
                "Root Cause Service: %s\n" +
                "Error Type: %s\n" +
                "Key Errors: %s",
                incident.getRootCauseService(),
                logs.stream()
                    .filter(l -> "ERROR".equals(l.getLogLevel()))
                    .findFirst()
                    .map(LogEntry::getErrorType)
                    .orElse("UNKNOWN"),
                logs.stream()
                    .filter(l -> "ERROR".equals(l.getLogLevel()))
                    .limit(3)
                    .map(LogEntry::getMessage)
                    .collect(Collectors.joining("; "))
        );

        try {
            String response = openAIService.generateAnalysis(systemPrompt, userPrompt);
            // Try to parse as JSON, if not valid, wrap it
            try {
                objectMapper.readTree(response);
                return response;
            } catch (Exception e) {
                // Not valid JSON, create structured format
                List<Map<String, Object>> steps = new ArrayList<>();
                steps.add(Map.of("step", 1, "action", response, "expected", "Issue resolved"));
                return objectMapper.writeValueAsString(steps);
            }
        } catch (Exception e) {
            log.error("Error generating runbook steps", e);
            return "[]";
        }
    }

    private Incident.Severity determineSeverity(List<LogEntry> logs) {
        long errorCount = logs.stream().filter(l -> "ERROR".equals(l.getLogLevel())).count();
        long criticalErrors = logs.stream()
                .filter(l -> "ERROR".equals(l.getLogLevel()))
                .filter(l -> l.getMessage() != null && (
                    l.getMessage().contains("OutOfMemory") ||
                    l.getMessage().contains("Timeout") ||
                    l.getMessage().contains("Connection refused")
                ))
                .count();

        if (criticalErrors > 10 || errorCount > 100) {
            return Incident.Severity.CRITICAL;
        } else if (errorCount > 50) {
            return Incident.Severity.HIGH;
        } else if (errorCount > 10) {
            return Incident.Severity.MEDIUM;
        } else {
            return Incident.Severity.LOW;
        }
    }
}

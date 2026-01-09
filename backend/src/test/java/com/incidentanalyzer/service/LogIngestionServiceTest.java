package com.incidentanalyzer.service;

import com.incidentanalyzer.model.LogEntry;
import com.incidentanalyzer.repository.IncidentRepository;
import com.incidentanalyzer.repository.LogEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LogIngestionServiceTest {

    @Mock
    private LogEntryRepository logEntryRepository;

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private IncidentCorrelationService correlationService;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private LogIngestionService logIngestionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testIngestJsonLogs() {
        String jsonLogs = """
            [
                {
                    "timestamp": "2024-01-15T10:00:00.000Z",
                    "service": "user-service",
                    "level": "ERROR",
                    "message": "Test error"
                }
            ]
            """;

        when(logEntryRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<LogEntry> entries = logIngestionService.ingestLogs(jsonLogs, "json");

        assertNotNull(entries);
        assertFalse(entries.isEmpty());
        assertEquals("user-service", entries.get(0).getServiceName());
        assertEquals("ERROR", entries.get(0).getLogLevel());
    }

    @Test
    void testIngestTextLogs() {
        String textLogs = """
            2024-01-15 10:00:00.000 [ERROR] user-service: Test error message
            2024-01-15 10:00:01.000 [INFO] payment-service: Processing payment
            """;

        when(logEntryRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<LogEntry> entries = logIngestionService.ingestLogs(textLogs, "text");

        assertNotNull(entries);
        assertFalse(entries.isEmpty());
    }
}

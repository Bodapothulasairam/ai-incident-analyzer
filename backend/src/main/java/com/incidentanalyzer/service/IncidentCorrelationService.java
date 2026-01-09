package com.incidentanalyzer.service;

import com.incidentanalyzer.model.Incident;
import com.incidentanalyzer.model.LogEntry;
import com.incidentanalyzer.repository.IncidentRepository;
import com.incidentanalyzer.repository.LogEntryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class IncidentCorrelationService {
    private final LogEntryRepository logEntryRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentAnalysisService analysisService;
    private final int correlationWindowSeconds;

    public IncidentCorrelationService(
            LogEntryRepository logEntryRepository,
            IncidentRepository incidentRepository,
            IncidentAnalysisService analysisService,
            @Value("${incident.analysis.correlation-window-seconds:300}") int correlationWindowSeconds) {
        this.logEntryRepository = logEntryRepository;
        this.incidentRepository = incidentRepository;
        this.analysisService = analysisService;
        this.correlationWindowSeconds = correlationWindowSeconds;
    }

    @Transactional
    public void correlateLogs(List<LogEntry> newLogs) {
        // Filter error logs
        List<LogEntry> errorLogs = newLogs.stream()
                .filter(log -> "ERROR".equals(log.getLogLevel()) || "WARN".equals(log.getLogLevel()))
                .collect(Collectors.toList());

        if (errorLogs.isEmpty()) {
            return;
        }

        // Group logs by time windows and correlation IDs
        Map<String, List<LogEntry>> correlatedGroups = new HashMap<>();

        for (LogEntry log : errorLogs) {
            String groupKey = findCorrelationGroup(log, errorLogs);
            correlatedGroups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(log);
        }

        // Create or update incidents
        for (Map.Entry<String, List<LogEntry>> group : correlatedGroups.entrySet()) {
            List<LogEntry> groupLogs = group.getValue();
            if (groupLogs.size() < 2) {
                // Single log, might be part of existing incident
                correlateToExistingIncident(groupLogs.get(0));
            } else {
                // Multiple logs, create new incident or add to existing
                Incident incident = findOrCreateIncident(groupLogs);
                groupLogs.forEach(log -> {
                    log.setIncidentId(incident.getId());
                    logEntryRepository.save(log);
                });

                // Trigger analysis if incident is new
                if (incident.getStatus() == Incident.IncidentStatus.DETECTED) {
                    analysisService.analyzeIncident(incident.getId());
                }
            }
        }
    }

    private String findCorrelationGroup(LogEntry log, List<LogEntry> allLogs) {
        // Use correlation ID if available
        if (log.getCorrelationId() != null && !log.getCorrelationId().isEmpty()) {
            return "corr:" + log.getCorrelationId();
        }

        // Use trace ID if available
        if (log.getTraceId() != null && !log.getTraceId().isEmpty()) {
            return "trace:" + log.getTraceId();
        }

        // Group by time window and service
        Instant windowStart = log.getTimestamp().minusSeconds(correlationWindowSeconds);
        Instant windowEnd = log.getTimestamp().plusSeconds(correlationWindowSeconds);

        List<LogEntry> nearbyLogs = allLogs.stream()
                .filter(l -> l.getTimestamp().isAfter(windowStart) && 
                            l.getTimestamp().isBefore(windowEnd))
                .collect(Collectors.toList());

        if (nearbyLogs.size() > 1) {
            // Create group key based on time window
            long windowId = log.getTimestamp().getEpochSecond() / correlationWindowSeconds;
            return "time:" + windowId + ":service:" + log.getServiceName();
        }

        return "single:" + log.getId();
    }

    private void correlateToExistingIncident(LogEntry log) {
        Instant windowStart = log.getTimestamp().minusSeconds(correlationWindowSeconds * 2);
        Instant windowEnd = log.getTimestamp().plusSeconds(correlationWindowSeconds * 2);

        // Find existing incidents in time window
        List<Incident> existingIncidents = incidentRepository.findByStartTimeBetween(windowStart, windowEnd);

        // Try to match by service or correlation ID
        Optional<Incident> matchingIncident = existingIncidents.stream()
                .filter(incident -> {
                    try {
                        // Check if service is in affected services
                        String affectedServices = incident.getAffectedServices();
                        if (affectedServices != null && affectedServices.contains(log.getServiceName())) {
                            return true;
                        }
                    } catch (Exception e) {
                        log.warn("Error checking affected services", e);
                    }
                    return false;
                })
                .findFirst();

        if (matchingIncident.isPresent()) {
            log.setIncidentId(matchingIncident.get().getId());
            logEntryRepository.save(log);
        }
    }

    private Incident findOrCreateIncident(List<LogEntry> logs) {
        // Sort logs by timestamp
        logs.sort(Comparator.comparing(LogEntry::getTimestamp));

        Instant startTime = logs.get(0).getTimestamp();
        Instant endTime = logs.get(logs.size() - 1).getTimestamp();

        // Check for existing incident in time window
        List<Incident> existingIncidents = incidentRepository.findByStartTimeBetween(
            startTime.minusSeconds(correlationWindowSeconds),
            endTime.plusSeconds(correlationWindowSeconds)
        );

        // Try to find matching incident by service overlap
        Optional<Incident> matchingIncident = existingIncidents.stream()
                .filter(incident -> {
                    Set<String> logServices = logs.stream()
                            .map(LogEntry::getServiceName)
                            .collect(Collectors.toSet());
                    
                    try {
                        String affectedServices = incident.getAffectedServices();
                        if (affectedServices != null) {
                            Set<String> incidentServices = new HashSet<>(
                                Arrays.asList(affectedServices.replaceAll("[\\[\\]\"]", "").split(","))
                            );
                            // Check for overlap
                            return !Collections.disjoint(logServices, incidentServices);
                        }
                    } catch (Exception e) {
                        log.warn("Error checking service overlap", e);
                    }
                    return false;
                })
                .findFirst();

        if (matchingIncident.isPresent()) {
            Incident incident = matchingIncident.get();
            // Update end time if needed
            if (endTime.isAfter(incident.getEndTime() != null ? incident.getEndTime() : incident.getStartTime())) {
                incident.setEndTime(endTime);
                incidentRepository.save(incident);
            }
            return incident;
        }

        // Create new incident
        Incident newIncident = Incident.builder()
                .incidentId(UUID.randomUUID().toString())
                .startTime(startTime)
                .endTime(endTime)
                .status(Incident.IncidentStatus.DETECTED)
                .severity(Incident.Severity.MEDIUM) // Will be updated during analysis
                .build();

        return incidentRepository.save(newIncident);
    }
}

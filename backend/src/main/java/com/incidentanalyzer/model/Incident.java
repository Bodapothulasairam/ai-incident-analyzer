package com.incidentanalyzer.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "incidents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String incidentId; // UUID

    @Column(nullable = false)
    private Instant startTime;

    @Column
    private Instant endTime;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private IncidentStatus status; // DETECTED, ANALYZING, RESOLVED, FALSE_POSITIVE

    @Column(name = "root_cause_service")
    private String rootCauseService;

    @Column(name = "severity", nullable = false)
    @Enumerated(EnumType.STRING)
    private Severity severity; // CRITICAL, HIGH, MEDIUM, LOW

    @Column(name = "executive_summary", columnDefinition = "TEXT")
    private String executiveSummary;

    @Column(name = "root_cause_analysis", columnDefinition = "TEXT")
    private String rootCauseAnalysis;

    @Column(name = "error_propagation_chain", columnDefinition = "JSONB")
    private String errorPropagationChain; // JSON array of services

    @Column(name = "failure_patterns", columnDefinition = "JSONB")
    private String failurePatterns; // JSON array of detected patterns

    @Column(name = "recommendations", columnDefinition = "TEXT")
    private String recommendations;

    @Column(name = "runbook_steps", columnDefinition = "JSONB")
    private String runbookSteps; // JSON array of steps

    @Column(name = "affected_services", columnDefinition = "JSONB")
    private String affectedServices; // JSON array of service names

    @Column(name = "log_count")
    private Integer logCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public enum IncidentStatus {
        DETECTED, ANALYZING, RESOLVED, FALSE_POSITIVE
    }

    public enum Severity {
        CRITICAL, HIGH, MEDIUM, LOW
    }
}

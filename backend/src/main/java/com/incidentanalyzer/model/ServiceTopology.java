package com.incidentanalyzer.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "service_topologies")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceTopology {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String topologyId; // UUID

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "services", columnDefinition = "JSONB", nullable = false)
    private String services; // JSON array of service definitions

    @Column(name = "dependencies", columnDefinition = "JSONB", nullable = false)
    private String dependencies; // JSON array of dependency relationships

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

    // Inner classes for JSON structure
    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class Service {
        private String name;
        private String type; // API, DATABASE, CACHE, QUEUE, etc.
        private String environment;
        private String version;
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class Dependency {
        private String from;
        private String to;
        private String type; // HTTP, GRPC, DATABASE, MESSAGE_QUEUE, etc.
        private Integer timeoutMs;
        private Boolean critical;
    }
}

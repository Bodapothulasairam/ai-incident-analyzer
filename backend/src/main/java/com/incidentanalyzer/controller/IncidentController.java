package com.incidentanalyzer.controller;

import com.incidentanalyzer.model.Incident;
import com.incidentanalyzer.repository.IncidentRepository;
import com.incidentanalyzer.service.IncidentAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
@Tag(name = "Incidents", description = "Incident management and analysis APIs")
public class IncidentController {
    private final IncidentRepository incidentRepository;
    private final IncidentAnalysisService analysisService;

    @GetMapping
    @Operation(summary = "List incidents", description = "Get all incidents with optional filters")
    public ResponseEntity<List<Incident>> listIncidents(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity) {
        List<Incident> incidents;
        
        if (status != null) {
            incidents = incidentRepository.findByStatus(Incident.IncidentStatus.valueOf(status.toUpperCase()));
        } else if (severity != null) {
            incidents = incidentRepository.findBySeverity(Incident.Severity.valueOf(severity.toUpperCase()));
        } else {
            incidents = incidentRepository.findAll();
        }
        
        return ResponseEntity.ok(incidents);
    }

    @GetMapping("/active")
    @Operation(summary = "Get active incidents", description = "Get all non-resolved incidents")
    public ResponseEntity<List<Incident>> getActiveIncidents() {
        return ResponseEntity.ok(incidentRepository.findActiveIncidents());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get incident", description = "Get incident by ID")
    public ResponseEntity<Incident> getIncident(@PathVariable Long id) {
        return incidentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/incident-id/{incidentId}")
    @Operation(summary = "Get incident by UUID", description = "Get incident by incident ID (UUID)")
    public ResponseEntity<Incident> getIncidentByUuid(@PathVariable String incidentId) {
        return incidentRepository.findByIncidentId(incidentId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/analyze")
    @Operation(summary = "Trigger analysis", description = "Manually trigger AI analysis for an incident")
    public ResponseEntity<Void> triggerAnalysis(@PathVariable Long id) {
        Optional<Incident> incident = incidentRepository.findById(id);
        if (incident.isPresent()) {
            analysisService.analyzeIncident(id);
            return ResponseEntity.accepted().build();
        }
        return ResponseEntity.notFound().build();
    }
}

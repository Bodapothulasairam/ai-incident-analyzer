package com.incidentanalyzer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidentanalyzer.model.ServiceTopology;
import com.incidentanalyzer.repository.ServiceTopologyRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/topology")
@RequiredArgsConstructor
@Tag(name = "Service Topology", description = "Service topology management APIs")
public class ServiceTopologyController {
    private final ServiceTopologyRepository topologyRepository;
    private final ObjectMapper objectMapper;

    @PostMapping
    @Operation(summary = "Create topology", description = "Create or update service topology")
    public ResponseEntity<ServiceTopology> createTopology(@RequestBody TopologyRequest request) {
        try {
            ServiceTopology topology = ServiceTopology.builder()
                    .topologyId(UUID.randomUUID().toString())
                    .name(request.name)
                    .description(request.description)
                    .services(objectMapper.writeValueAsString(request.services))
                    .dependencies(objectMapper.writeValueAsString(request.dependencies))
                    .build();

            return ResponseEntity.ok(topologyRepository.save(topology));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping
    @Operation(summary = "List topologies", description = "Get all service topologies")
    public ResponseEntity<List<ServiceTopology>> listTopologies() {
        return ResponseEntity.ok(topologyRepository.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get topology", description = "Get topology by ID")
    public ResponseEntity<ServiceTopology> getTopology(@PathVariable Long id) {
        return topologyRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/name/{name}")
    @Operation(summary = "Get topology by name", description = "Get topology by name")
    public ResponseEntity<ServiceTopology> getTopologyByName(@PathVariable String name) {
        return topologyRepository.findByName(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Request DTO
    public static class TopologyRequest {
        public String name;
        public String description;
        public List<ServiceTopology.Service> services;
        public List<ServiceTopology.Dependency> dependencies;
    }
}

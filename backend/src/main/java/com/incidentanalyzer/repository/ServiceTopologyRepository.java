package com.incidentanalyzer.repository;

import com.incidentanalyzer.model.ServiceTopology;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ServiceTopologyRepository extends JpaRepository<ServiceTopology, Long> {
    Optional<ServiceTopology> findByTopologyId(String topologyId);
    
    Optional<ServiceTopology> findByName(String name);
}

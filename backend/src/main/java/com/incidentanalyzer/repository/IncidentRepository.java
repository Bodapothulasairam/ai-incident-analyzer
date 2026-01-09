package com.incidentanalyzer.repository;

import com.incidentanalyzer.model.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface IncidentRepository extends JpaRepository<Incident, Long> {
    Optional<Incident> findByIncidentId(String incidentId);
    
    List<Incident> findByStatus(Incident.IncidentStatus status);
    
    List<Incident> findBySeverity(Incident.Severity severity);
    
    List<Incident> findByStartTimeBetween(Instant start, Instant end);
    
    @Query("SELECT i FROM Incident i WHERE i.status != 'RESOLVED' ORDER BY i.startTime DESC")
    List<Incident> findActiveIncidents();
}

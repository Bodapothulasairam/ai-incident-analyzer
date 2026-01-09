package com.incidentanalyzer.repository;

import com.incidentanalyzer.model.LogEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface LogEntryRepository extends JpaRepository<LogEntry, Long> {
    List<LogEntry> findByServiceNameAndTimestampBetween(
        String serviceName, Instant start, Instant end);
    
    List<LogEntry> findByIncidentId(Long incidentId);
    
    List<LogEntry> findByTimestampBetween(Instant start, Instant end);
    
    @Query("SELECT l FROM LogEntry l WHERE l.timestamp BETWEEN :start AND :end " +
           "AND l.logLevel IN ('ERROR', 'WARN') ORDER BY l.timestamp ASC")
    List<LogEntry> findErrorLogsInTimeRange(
        @Param("start") Instant start, @Param("end") Instant end);
    
    @Query("SELECT DISTINCT l.serviceName FROM LogEntry l WHERE l.timestamp BETWEEN :start AND :end")
    List<String> findDistinctServicesInTimeRange(
        @Param("start") Instant start, @Param("end") Instant end);
    
    List<LogEntry> findByCorrelationId(String correlationId);
    
    List<LogEntry> findByTraceId(String traceId);
}

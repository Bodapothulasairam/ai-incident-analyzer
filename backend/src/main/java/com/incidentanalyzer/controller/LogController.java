package com.incidentanalyzer.controller;

import com.incidentanalyzer.model.LogEntry;
import com.incidentanalyzer.service.LogIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
@Tag(name = "Logs", description = "Log ingestion and retrieval APIs")
public class LogController {
    private final LogIngestionService logIngestionService;

    @PostMapping("/upload")
    @Operation(summary = "Upload logs", description = "Upload logs in JSON or text format")
    public ResponseEntity<List<LogEntry>> uploadLogs(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "format", defaultValue = "text") String format) {
        try {
            String content = new String(file.getBytes());
            List<LogEntry> entries = logIngestionService.ingestLogs(content, format);
            return ResponseEntity.ok(entries);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/ingest")
    @Operation(summary = "Ingest logs", description = "Ingest logs from request body")
    public ResponseEntity<List<LogEntry>> ingestLogs(
            @RequestBody String logsText,
            @RequestParam(value = "format", defaultValue = "text") String format) {
        try {
            List<LogEntry> entries = logIngestionService.ingestLogs(logsText, format);
            return ResponseEntity.ok(entries);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}

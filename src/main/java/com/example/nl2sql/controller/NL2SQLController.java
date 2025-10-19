package com.example.nl2sql.controller;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.nl2sql.model.QueryHistory;
import com.example.nl2sql.model.QueryRequest;
import com.example.nl2sql.repository.QueryHistoryRepository;
import com.example.nl2sql.service.AIQueryService;
import com.example.nl2sql.service.DatabaseService;
import com.example.nl2sql.service.SchemaExtractorService;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api")
public class NL2SQLController {

    private static final Logger logger = LoggerFactory.getLogger(NL2SQLController.class);

    private final DatabaseService databaseService;
    private final QueryHistoryRepository queryHistoryRepository;
    private final AIQueryService aiQueryService;
    private final SchemaExtractorService schemaExtractorService;
    private final ObjectMapper objectMapper;

    public NL2SQLController(DatabaseService databaseService, QueryHistoryRepository queryHistoryRepository, AIQueryService aiQueryService, SchemaExtractorService schemaExtractorService) {
        this.databaseService = databaseService;
        this.queryHistoryRepository = queryHistoryRepository;
        this.aiQueryService = aiQueryService;
        this.schemaExtractorService = schemaExtractorService;
        this.objectMapper = new ObjectMapper();
    }

    @PostMapping("/query")
    public ResponseEntity<?> executeNLQuery(@RequestBody QueryRequest request) {
        String dbPath = request.getDatabasePath() != null ? request.getDatabasePath() : DatabaseService.getDatabasePath();
        if (dbPath == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "No database uploaded yet."));
        }

        try {
            // Get schema for AI using SchemaExtractorService
            String schema = schemaExtractorService.extractSchema(dbPath);

            // Convert NL query to SQL using AI service
            String sql = aiQueryService.generateSQL(request.getNaturalQuery(), schema);

            // Execute the query
            List<Map<String, Object>> results = databaseService.executeQuery(sql, dbPath);
            String resultJson = objectMapper.writeValueAsString(results);
            Map<String, Object> response = Map.of("sqlQuery", sql, "resultJson", resultJson);

            // Save to history
            QueryHistory history = new QueryHistory();
            history.setNaturalLanguageQuery(request.getNaturalQuery());
            history.setSqlQuery(sql);
            history.setResultJson(resultJson);
            history.setTimestamp(java.time.LocalDateTime.now());
            queryHistoryRepository.save(history);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error processing query", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/history")
    public List<QueryHistory> getHistory() {
        return queryHistoryRepository.findAll();
    }

    @GetMapping("/welcome")
    public Map<String, String> welcome() {
        logger.info("Request received: {} {}", "GET", "/nl2sql/welcome");
        return Map.of("message", "Welcome to the Spring Boot API Service!");
    }
}


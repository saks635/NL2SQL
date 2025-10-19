package com.example.nl2sql.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.nl2sql.model.SchemaRequest;
import com.example.nl2sql.service.SchemaExtractorService;

@RestController
@RequestMapping("/api")
public class SchemaController {

    private final SchemaExtractorService schemaExtractorService;

    public SchemaController(SchemaExtractorService schemaExtractorService) {
        this.schemaExtractorService = schemaExtractorService;
    }

    @PostMapping("/schema")
    public ResponseEntity<?> getDatabaseSchema(@RequestBody SchemaRequest request) {
        String dbPath = request.getDatabasePath();

        if (dbPath == null || dbPath.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No database path provided."));
        }

        try {
            String schema = schemaExtractorService.extractSchema(dbPath);
            // For now, return as a simple string. Frontend will need to parse it.
            // TODO: Return structured JSON for better frontend integration
            return ResponseEntity.ok(Map.of("schema", schema));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}

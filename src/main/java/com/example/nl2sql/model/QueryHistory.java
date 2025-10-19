package com.example.nl2sql.model;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class QueryHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    private String naturalLanguageQuery;
    @Lob
    private String sqlQuery;
    @Lob
    private String resultJson;

    private LocalDateTime timestamp;

    public QueryHistory() {}

    public QueryHistory(Long id, String naturalLanguageQuery, String sqlQuery, String resultJson, LocalDateTime timestamp) {
        this.id = id;
        this.naturalLanguageQuery = naturalLanguageQuery;
        this.sqlQuery = sqlQuery;
        this.resultJson = resultJson;
        this.timestamp = timestamp;
    }

    // Getters
    public Long getId() { return id; }
    public String getNaturalLanguageQuery() { return naturalLanguageQuery; }
    public String getSqlQuery() { return sqlQuery; }
    public String getResultJson() { return resultJson; }
    public LocalDateTime getTimestamp() { return timestamp; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setNaturalLanguageQuery(String naturalLanguageQuery) { this.naturalLanguageQuery = naturalLanguageQuery; }
    public void setSqlQuery(String sqlQuery) { this.sqlQuery = sqlQuery; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    // Builder pattern
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String naturalLanguageQuery;
        private String sqlQuery;
        private String resultJson;
        private LocalDateTime timestamp;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder naturalLanguageQuery(String naturalLanguageQuery) { this.naturalLanguageQuery = naturalLanguageQuery; return this; }
        public Builder sqlQuery(String sqlQuery) { this.sqlQuery = sqlQuery; return this; }
        public Builder resultJson(String resultJson) { this.resultJson = resultJson; return this; }
        public Builder timestamp(LocalDateTime timestamp) { this.timestamp = timestamp; return this; }

        public QueryHistory build() {
            return new QueryHistory(id, naturalLanguageQuery, sqlQuery, resultJson, timestamp);
        }
    }
}


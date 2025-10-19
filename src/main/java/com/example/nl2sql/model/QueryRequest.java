package com.example.nl2sql.model;

import lombok.Data;

@Data
public class QueryRequest {
    private String naturalQuery;
    private String databasePath;

    public String getNaturalQuery() {
        return naturalQuery;
    }

    public String getDatabasePath() {
        return databasePath;
    }
}


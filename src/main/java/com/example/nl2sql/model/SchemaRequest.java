package com.example.nl2sql.model;

public class SchemaRequest {
    private String databasePath;

    public SchemaRequest() {}

    public SchemaRequest(String databasePath) {
        this.databasePath = databasePath;
    }

    public String getDatabasePath() {
        return databasePath;
    }

    public void setDatabasePath(String databasePath) {
        this.databasePath = databasePath;
    }
}

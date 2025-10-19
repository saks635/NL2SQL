package com.example.nl2sql.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.sql.*;
import java.util.*;

@Service
public class SQLExecutorService {

    public String executeSQL(String dbPath, String sqlQuery) throws Exception {
        if (dbPath.endsWith(".sqlite") || dbPath.endsWith(".db")) {
            return executeSQLiteSQL(dbPath, sqlQuery);
        } else if (dbPath.endsWith(".xlsx")) {
            return executeExcelSQL(dbPath, sqlQuery);
        }
        throw new IllegalArgumentException("Unsupported file type for SQL execution.");
    }

    private String executeSQLiteSQL(String dbPath, String sqlQuery) throws Exception {
        List<Map<String, Object>> results = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sqlQuery)) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columns = metaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columns; i++) {
                    row.put(metaData.getColumnName(i), rs.getObject(i));
                }
                results.add(row);
            }
        }

        return new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(results);
    }

    private String executeExcelSQL(String filePath, String sqlQuery) throws Exception {
        // For Excel, we'll simulate a simple query execution by returning sheet data
        // In a real implementation, you might use a library like Apache Calcite or similar
        // For now, return a message indicating Excel queries are not fully supported
        return "Excel file query execution is not yet implemented. Please use SQLite files for full SQL support.";
    }
}


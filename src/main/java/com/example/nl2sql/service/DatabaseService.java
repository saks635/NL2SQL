package com.example.nl2sql.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class DatabaseService {

    public List<Map<String, Object>> executeQuery(String sql, String dbPath) throws SQLException {
        List<Map<String, Object>> resultList = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(meta.getColumnName(i), rs.getObject(i));
                }
                resultList.add(row);
            }
        }
        return resultList;
    }

    // Deprecated: Use executeQuery(String sql, String dbPath) instead
    @Deprecated
    public List<Map<String, Object>> executeQuery(String sql) throws SQLException {
        throw new UnsupportedOperationException("Use executeQuery(String sql, String dbPath) instead");
    }

    // Keep static methods for backward compatibility, but mark as deprecated
    private static String databasePath;

    @Deprecated
    public static void setDatabasePath(String path) {
        databasePath = path;
    }

    @Deprecated
    public static String getDatabasePath() {
        return databasePath;
    }
}

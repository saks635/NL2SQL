package com.example.nl2sql.service;

import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class SchemaExtractorService {

    public String extractSchema(String dbPath) throws Exception {
        if (dbPath == null || dbPath.isEmpty()) {
            throw new IllegalArgumentException("Database path cannot be null or empty");
        }
        if (dbPath.endsWith(".sqlite") || dbPath.endsWith(".db")) {
            return extractSQLiteSchema(dbPath);
        } else if (dbPath.endsWith(".xlsx")) {
            return extractExcelSchema(dbPath);
        }
        return "Unsupported file type.";
    }

    private String extractSQLiteSchema(String dbPath) throws Exception {
        StringBuilder schema = new StringBuilder();
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            DatabaseMetaData metaData = conn.getMetaData();
            ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"});
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                schema.append("Table: ").append(tableName).append("\nColumns:\n");
                ResultSet columns = metaData.getColumns(null, null, tableName, null);
                while (columns.next()) {
                    schema.append(" - ")
                            .append(columns.getString("COLUMN_NAME"))
                            .append(" (")
                            .append(columns.getString("TYPE_NAME"))
                            .append(")\n");
                }
                columns.close();
                schema.append("\n");
            }
        }
        return schema.toString();
    }

    private String extractExcelSchema(String filePath) throws Exception {
        StringBuilder schema = new StringBuilder();
        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String sheetName = sheet.getSheetName();
                schema.append("Table: ").append(sheetName).append("\nColumns:\n");

                Row headerRow = sheet.getRow(0);
                if (headerRow != null) {
                    for (Cell cell : headerRow) {
                        String columnName = cell.getStringCellValue();
                        schema.append(" - ").append(columnName).append(" (VARCHAR)\n");
                    }
                }
                schema.append("\n");
            }
        }
        return schema.toString();
    }
}


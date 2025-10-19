package com.example.nl2sql.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.text.similarity.LevenshteinDistance;
import org.springframework.stereotype.Service;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;

@Service
public class AIQueryService {

    // @Autowired(required = false)
    // private VertexAiGeminiChatModel chatModel;

    private static final Set<String> AGGREGATE_KEYWORDS = Set.of("count", "sum", "average", "avg", "max", "min", "total");
    private static final Set<String> GROUP_KEYWORDS = Set.of("by", "per", "each", "grouped");
    private static final Set<String> ORDER_KEYWORDS = Set.of("sort", "order", "arrange", "highest", "lowest", "top", "bottom");
    private static final Set<String> COMPARISON_KEYWORDS = Set.of("greater", "less", "more", "fewer", "above", "below", "equal");
    private static final Set<String> NUMERIC_TYPES = Set.of("INTEGER", "INT", "BIGINT", "SMALLINT", "TINYINT", "DECIMAL", "NUMERIC", "FLOAT", "DOUBLE", "REAL");

    public String generateSQL(String naturalQuery, String schema) {
        // Generate SQL from Groq API only
        // String javaSql = generateSQLFromJava(naturalQuery, schema); // Commented out Java logic

        String pythonSql = callGroqAPI(naturalQuery, schema);

        // Return Groq API result directly
        // return selectBestSQL(javaSql, pythonSql); // Commented out selection logic
        return pythonSql;
    }

    private String generateSQLFromJava(String naturalQuery, String schema) {
        // Always use advanced SQL generation since Vertex AI is commented out
        return generateAdvancedSQL(naturalQuery, schema);
    }

    private String callGroqAPI(String naturalQuery, String schema) {
        try {
            ProcessBuilder pb = new ProcessBuilder("python", "python/groq_api.py", naturalQuery, schema);
            pb.directory(new File(System.getProperty("user.dir")));
            Process process = pb.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }

            int exitCode = process.waitFor();
            if (exitCode == 0) {
                return output.toString().trim();
            } else {
                BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                StringBuilder errorOutput = new StringBuilder();
                while ((line = errorReader.readLine()) != null) {
                    errorOutput.append(line).append("\n");
                }
                System.err.println("Groq API Error: " + errorOutput.toString());
                return "SELECT 1 AS 'No matching query found';";
            }
        } catch (Exception e) {
            System.err.println("Error calling Groq API: " + e.getMessage());
            return "SELECT 1 AS 'No matching query found';";
        }
    }

    private String selectBestSQL(String javaSql, String pythonSql) {
        String fallback = "SELECT 1 AS 'No matching query found';";

        String javaClean = javaSql.trim().toLowerCase().replace(" ", "").replace("\n", "");
        String pythonClean = pythonSql.trim().toLowerCase().replace(" ", "").replace("\n", "");

        if (javaClean.equals(fallback) && !pythonClean.equals(fallback)) {
            return pythonSql;
        } else if (!javaClean.equals(fallback) && pythonClean.equals(fallback)) {
            return javaSql;
        } else if (!javaClean.equals(fallback) && !pythonClean.equals(fallback)) {
            // Both valid, prefer shorter
            if (javaSql.length() <= pythonSql.length()) {
                return javaSql;
            } else {
                return pythonSql;
            }
        } else {
            // Both fallback, return Java
            return javaSql;
        }
    }

    private String generateAdvancedSQL(String naturalQuery, String schema) {
        String lowerQuery = naturalQuery.toLowerCase();
        Map<String, List<String>> schemaMap = parseSchema(schema);
        Map<String, String> columnTypes = parseColumnTypes(schema);

        QueryContext ctx = analyzeQuery(lowerQuery, schemaMap);

        // Handle aggregation queries
        if (ctx.hasAggregation) {
            return buildAggregationQuery(ctx, schemaMap, columnTypes);
        }

        // Handle join queries
        if (ctx.requiresJoin) {
            return buildJoinQuery(ctx, schemaMap, columnTypes);
        }

        // Handle subqueries
        if (ctx.requiresSubquery) {
            return buildSubquery(ctx, schemaMap, columnTypes);
        }

        // Handle filtered queries
        if (ctx.hasFilter) {
            return buildFilteredQuery(ctx, schemaMap, columnTypes);
        }

        // Fallback to basic query
        return generateBasicSQL(naturalQuery, schema);
    }

    private boolean isValidSQL(String sql) {
        return isValidSQL(sql, "");
    }

    private List<String> findRelatedTables(String query, Map<String, List<String>> schemaMap) {
        List<String> relatedTables = new ArrayList<>();
        String primaryTable = extractTableName(query, schemaMap);

        if (primaryTable != null) {
            relatedTables.add(primaryTable);
        }

        // Find other tables mentioned in the query
        for (String tableName : schemaMap.keySet()) {
            if (!tableName.equals(primaryTable) && query.contains(tableName.toLowerCase())) {
                relatedTables.add(tableName);
            }
        }

        // If no other tables found, try to infer relationships based on common patterns
        if (relatedTables.size() == 1 && primaryTable != null) {
            for (String tableName : schemaMap.keySet()) {
                if (!tableName.equals(primaryTable)) {
                    // Check if there's a potential foreign key relationship
                    String foreignKey = findForeignKey(primaryTable, tableName, schemaMap);
                    if (foreignKey != null) {
                        relatedTables.add(tableName);
                        break; // Add only one related table for now
                    }
                }
            }
        }

        return relatedTables;
    }

    private QueryContext analyzeQuery(String query, Map<String, List<String>> schemaMap) {
        QueryContext ctx = new QueryContext();

        ctx.originalQuery = query;
        ctx.primaryTable = extractTableName(query, schemaMap);
        ctx.columns = extractColumns(query, schemaMap, ctx.primaryTable);

        // Detect aggregation
        for (String keyword : AGGREGATE_KEYWORDS) {
            if (query.contains(keyword)) {
                ctx.hasAggregation = true;
                ctx.aggregateFunction = keyword.equals("average") ? "avg" : keyword;
                break;
            }
        }

        // Detect grouping
        ctx.hasGroupBy = GROUP_KEYWORDS.stream().anyMatch(query::contains);

        // Detect ordering
        ctx.hasOrderBy = ORDER_KEYWORDS.stream().anyMatch(query::contains);
        if (query.contains("highest") || query.contains("top") || query.contains("descending")) {
            ctx.orderDirection = "DESC";
        } else if (query.contains("lowest") || query.contains("bottom") || query.contains("ascending")) {
            ctx.orderDirection = "ASC";
        }

        // Detect limit
        Pattern limitPattern = Pattern.compile("(top|first|last)\\s+(\\d+)");
        Matcher limitMatcher = limitPattern.matcher(query);
        if (limitMatcher.find()) {
            ctx.limit = Integer.parseInt(limitMatcher.group(2));
        }

        // Detect joins - improved to find all related tables
        ctx.relatedTables = findRelatedTables(query, schemaMap);
        ctx.requiresJoin = ctx.relatedTables.size() > 1;

        // Detect filters
        ctx.filters = extractFilters(query, schemaMap, ctx.primaryTable);
        ctx.hasFilter = !ctx.filters.isEmpty();

        // Detect comparisons
        ctx.hasComparison = COMPARISON_KEYWORDS.stream().anyMatch(query::contains);
        if (ctx.hasComparison) {
            ctx.comparisonOperator = extractComparisonOperator(query);
            ctx.comparisonValue = extractComparisonValue(query);
        }

        // Detect subquery needs
        ctx.requiresSubquery = query.contains("who") || query.contains("which") ||
                               query.contains("that have") || query.contains("with");

        return ctx;
    }

    private String buildAggregationQuery(QueryContext ctx, Map<String, List<String>> schemaMap, Map<String, String> columnTypes) {
        StringBuilder sql = new StringBuilder("SELECT ");

        String aggregateColumn = findAggregateColumn(ctx, schemaMap, columnTypes);

        if (ctx.hasGroupBy) {
            String groupColumn = findGroupByColumn(ctx, schemaMap);
            if (groupColumn != null) {
                sql.append(groupColumn).append(", ");
            }
        }

        String aggFunc = ctx.aggregateFunction.toUpperCase();
        if (aggFunc.equals("AVERAGE")) aggFunc = "AVG";
        if (aggFunc.equals("TOTAL")) aggFunc = "SUM";

        sql.append(aggFunc).append("(").append(aggregateColumn != null ? aggregateColumn : "*").append(")");
        sql.append(" AS ").append(aggFunc.toLowerCase()).append("_result");

        sql.append(" FROM ").append(ctx.primaryTable);

        if (ctx.requiresJoin && ctx.relatedTables.size() > 1) {
            appendJoins(sql, ctx, schemaMap);
        }

        if (ctx.hasFilter) {
            sql.append(" WHERE ");
            appendFilters(sql, ctx);
        }

        if (ctx.hasGroupBy) {
            String groupColumn = findGroupByColumn(ctx, schemaMap);
            if (groupColumn != null) {
                sql.append(" GROUP BY ").append(groupColumn);
            }
        }

        if (ctx.hasOrderBy) {
            sql.append(" ORDER BY ").append(aggFunc).append("(").append(aggregateColumn != null ? aggregateColumn : "*").append(")");
            sql.append(" ").append(ctx.orderDirection);
        }

        if (ctx.limit > 0) {
            sql.append(" LIMIT ").append(ctx.limit);
        }

        sql.append(";");
        return sql.toString();
    }

    private String buildJoinQuery(QueryContext ctx, Map<String, List<String>> schemaMap, Map<String, String> columnTypes) {
        StringBuilder sql = new StringBuilder("SELECT ");

        if (ctx.columns.isEmpty()) {
            sql.append("*");
        } else {
            sql.append(String.join(", ", ctx.columns));
        }

        sql.append(" FROM ").append(ctx.primaryTable).append(" t1");

        appendJoins(sql, ctx, schemaMap);

        if (ctx.hasFilter) {
            sql.append(" WHERE ");
            appendFilters(sql, ctx);
        }

        if (ctx.hasOrderBy && !ctx.columns.isEmpty()) {
            sql.append(" ORDER BY ").append(ctx.columns.get(0)).append(" ").append(ctx.orderDirection);
        }

        if (ctx.limit > 0) {
            sql.append(" LIMIT ").append(ctx.limit);
        }

        sql.append(";");
        return sql.toString();
    }

    private String buildSubquery(QueryContext ctx, Map<String, List<String>> schemaMap, Map<String, String> columnTypes) {
        StringBuilder sql = new StringBuilder("SELECT ");

        if (ctx.columns.isEmpty()) {
            sql.append("*");
        } else {
            sql.append(String.join(", ", ctx.columns));
        }

        sql.append(" FROM ").append(ctx.primaryTable);
        sql.append(" WHERE ");

        // Build subquery condition
        if (ctx.requiresJoin && ctx.relatedTables.size() > 1) {
            String foreignKey = findForeignKey(ctx.primaryTable, ctx.relatedTables.get(1), schemaMap);
            if (foreignKey != null) {
                sql.append(foreignKey).append(" IN (SELECT ");
                String relatedPK = findPrimaryKey(ctx.relatedTables.get(1), schemaMap);
                sql.append(relatedPK).append(" FROM ").append(ctx.relatedTables.get(1));

                if (ctx.hasFilter) {
                    sql.append(" WHERE ");
                    appendFilters(sql, ctx);
                }

                sql.append(")");
            }
        }

        if (ctx.limit > 0) {
            sql.append(" LIMIT ").append(ctx.limit);
        }

        sql.append(";");
        return sql.toString();
    }

    private String buildFilteredQuery(QueryContext ctx, Map<String, List<String>> schemaMap, Map<String, String> columnTypes) {
        StringBuilder sql = new StringBuilder("SELECT ");

        if (ctx.columns.isEmpty()) {
            sql.append("*");
        } else {
            sql.append(String.join(", ", ctx.columns));
        }

        sql.append(" FROM ").append(ctx.primaryTable);

        if (ctx.hasFilter) {
            sql.append(" WHERE ");
            appendFilters(sql, ctx);
        }

        if (ctx.hasOrderBy && !ctx.columns.isEmpty()) {
            sql.append(" ORDER BY ").append(ctx.columns.get(0)).append(" ").append(ctx.orderDirection);
        }

        if (ctx.limit > 0) {
            sql.append(" LIMIT ").append(ctx.limit);
        }

        sql.append(";");
        return sql.toString();
    }

    private void appendJoins(StringBuilder sql, QueryContext ctx, Map<String, List<String>> schemaMap) {
        for (int i = 1; i < ctx.relatedTables.size(); i++) {
            String relatedTable = ctx.relatedTables.get(i);
            String joinCondition = findJoinCondition(schemaMap, ctx.primaryTable, relatedTable);

            if (joinCondition != null) {
                sql.append(" JOIN ").append(relatedTable).append(" t").append(i + 1);
                sql.append(" ON ").append(joinCondition.replace("t.", "t1.").replace("r.", "t" + (i + 1) + "."));
            }
        }
    }

    private void appendFilters(StringBuilder sql, QueryContext ctx) {
        List<String> filterConditions = new ArrayList<>();

        for (Map.Entry<String, String> filter : ctx.filters.entrySet()) {
            String column = filter.getKey();
            String value = filter.getValue();

            if (value.matches("\\d+")) {
                filterConditions.add(column + " = " + value);
            } else {
                filterConditions.add(column + " LIKE '%" + value + "%'");
            }
        }

        if (ctx.hasComparison && ctx.comparisonValue != null) {
            String column = ctx.columns.isEmpty() ? "id" : ctx.columns.get(0);
            filterConditions.add(column + " " + ctx.comparisonOperator + " " + ctx.comparisonValue);
        }

        sql.append(String.join(" AND ", filterConditions));
    }

    private List<String> extractColumns(String query, Map<String, List<String>> schemaMap, String tableName) {
        List<String> columns = new ArrayList<>();

        if (tableName == null || !schemaMap.containsKey(tableName)) {
            return columns;
        }

        for (String col : schemaMap.get(tableName)) {
            if (query.contains(col.toLowerCase())) {
                columns.add(col);
            }
        }

        return columns;
    }

    private Map<String, String> extractFilters(String query, Map<String, List<String>> schemaMap, String tableName) {
        Map<String, String> filters = new HashMap<>();

        Pattern wherePattern = Pattern.compile("where\\s+(\\w+)\\s*=\\s*['\"]?([^'\"\\s]+)['\"]?");
        Matcher whereMatcher = wherePattern.matcher(query);

        while (whereMatcher.find()) {
            filters.put(whereMatcher.group(1), whereMatcher.group(2));
        }

        // Extract "by X" or "from X" patterns
        Pattern byPattern = Pattern.compile("(?:by|from|with|named|called)\\s+['\"]?([^'\"\\s,]+)['\"]?");
        Matcher byMatcher = byPattern.matcher(query);

        if (byMatcher.find() && tableName != null && schemaMap.containsKey(tableName)) {
            String value = byMatcher.group(1);
            String nameColumn = findNameColumn(schemaMap, tableName);
            if (nameColumn != null) {
                filters.put(nameColumn, value);
            }
        }

        return filters;
    }

    private String findAggregateColumn(QueryContext ctx, Map<String, List<String>> schemaMap, Map<String, String> columnTypes) {
        if (ctx.primaryTable == null || !schemaMap.containsKey(ctx.primaryTable)) {
            return "*";
        }

        // Look for numeric columns for sum/avg
        if (ctx.aggregateFunction.equals("sum") || ctx.aggregateFunction.equals("avg")) {
            for (String col : schemaMap.get(ctx.primaryTable)) {
                String type = columnTypes.getOrDefault(ctx.primaryTable + "." + col, "");
                if (type.contains("INT") || type.contains("DECIMAL") || type.contains("NUMERIC")) {
                    if (ctx.originalQuery.contains(col.toLowerCase())) {
                        return col;
                    }
                }
            }
        }

        return "*";
    }

    private String findGroupByColumn(QueryContext ctx, Map<String, List<String>> schemaMap) {
        if (ctx.primaryTable == null || !schemaMap.containsKey(ctx.primaryTable)) {
            return null;
        }

        for (String col : schemaMap.get(ctx.primaryTable)) {
            if (ctx.originalQuery.contains(col.toLowerCase())) {
                return col;
            }
        }

        return findNameColumn(schemaMap, ctx.primaryTable);
    }

    private String findNameColumn(Map<String, List<String>> schemaMap, String tableName) {
        if (!schemaMap.containsKey(tableName)) return null;

        for (String col : schemaMap.get(tableName)) {
            if (col.equalsIgnoreCase("Name") || col.equalsIgnoreCase("Title") || col.endsWith("Name")) {
                return col;
            }
        }

        return null;
    }

    private String findPrimaryKey(String tableName, Map<String, List<String>> schemaMap) {
        if (!schemaMap.containsKey(tableName)) return "id";

        List<String> columns = schemaMap.get(tableName);
        for (String col : columns) {
            if (col.equalsIgnoreCase("id") || col.equalsIgnoreCase(tableName + "Id")) {
                return col;
            }
        }

        return columns.isEmpty() ? "id" : columns.get(0);
    }

    private String findForeignKey(String table1, String table2, Map<String, List<String>> schemaMap) {
        if (!schemaMap.containsKey(table1)) return null;

        for (String col : schemaMap.get(table1)) {
            if (col.equalsIgnoreCase(table2 + "Id") || col.equalsIgnoreCase(table2 + "_id")) {
                return col;
            }
        }

        return null;
    }

    private String extractComparisonOperator(String query) {
        if (query.contains("greater") || query.contains("more") || query.contains("above")) return ">";
        if (query.contains("less") || query.contains("fewer") || query.contains("below")) return "<";
        if (query.contains("equal")) return "=";
        return "=";
    }

    private String extractComparisonValue(String query) {
        Pattern numberPattern = Pattern.compile("(?:greater|less|more|fewer|above|below|equal)\\s+(?:than\\s+)?([\\d.]+)");
        Matcher matcher = numberPattern.matcher(query);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private String generateBasicSQL(String naturalQuery, String schema) {
        String lowerQuery = naturalQuery.toLowerCase();
        Map<String, List<String>> schemaMap = parseSchema(schema);

        String tableName = extractTableName(lowerQuery, schemaMap);
        String columnName = extractColumnName(lowerQuery, schemaMap, tableName);

        if (lowerQuery.matches(".*(list|show) all (\\w+).*")) {
            if (tableName != null) return "SELECT * FROM " + tableName + ";";
        }

        if (tableName != null) return "SELECT * FROM " + tableName + " LIMIT 10;";

        return "SELECT 1 AS 'No matching query found';";
    }

    private Map<String, List<String>> parseSchema(String schema) {
        Map<String, List<String>> schemaMap = new HashMap<>();
        Pattern tablePattern = Pattern.compile("Table:\\s*(\\w+)");
        Pattern columnPattern = Pattern.compile("\\s*-\\s*(\\w+)\\s+");
        String[] lines = schema.split("\n");
        String currentTable = null;

        for (String line : lines) {
            Matcher tableMatcher = tablePattern.matcher(line);
            if (tableMatcher.find()) {
                currentTable = tableMatcher.group(1);
                schemaMap.put(currentTable, new ArrayList<>());
            } else if (currentTable != null) {
                Matcher columnMatcher = columnPattern.matcher(line);
                if (columnMatcher.find()) {
                    schemaMap.get(currentTable).add(columnMatcher.group(1));
                }
            }
        }
        return schemaMap;
    }

    private Map<String, String> parseColumnTypes(String schema) {
        Map<String, String> columnTypes = new HashMap<>();
        Pattern columnTypePattern = Pattern.compile("\\s*-\\s*(\\w+)\\s+\\(([^)]+)\\)");
        String[] lines = schema.split("\n");
        String currentTable = null;

        for (String line : lines) {
            if (line.trim().startsWith("Table:")) {
                currentTable = line.substring(line.indexOf(":") + 1).trim();
            } else {
                Matcher matcher = columnTypePattern.matcher(line);
                if (matcher.find() && currentTable != null) {
                    columnTypes.put(currentTable + "." + matcher.group(1), matcher.group(2));
                }
            }
        }
        return columnTypes;
    }

    private String extractTableName(String query, Map<String, List<String>> schemaMap) {
        for (String tableName : schemaMap.keySet()) {
            if (query.matches(".*\\b" + tableName.toLowerCase() + "\\b.*")) return tableName;
        }
        return fuzzyMatch(query, schemaMap.keySet());
    }

    private String extractColumnName(String query, Map<String, List<String>> schemaMap, String tableName) {
        if (tableName == null || !schemaMap.containsKey(tableName)) return null;
        List<String> columns = schemaMap.get(tableName);
        for (String col : columns) {
            if (query.matches(".*\\b" + col.toLowerCase() + "\\b.*")) return col;
        }
        return null;
    }

    private String findJoinCondition(Map<String, List<String>> schemaMap, String table1, String table2) {
        if (table1 == null || table2 == null) return null;
        List<String> columns1 = schemaMap.get(table1);
        List<String> columns2 = schemaMap.get(table2);

        for (String col1 : columns1) {
            for (String col2 : columns2) {
                if (col1.equalsIgnoreCase(table2 + "Id") && col2.equalsIgnoreCase("Id")) {
                    return "t." + col1 + " = r." + col2;
                }
                if (col2.equalsIgnoreCase(table1 + "Id") && col1.equalsIgnoreCase("Id")) {
                    return "t." + col1 + " = r." + col2;
                }
            }
        }
        return null;
    }

    private String buildEnhancedPrompt(String naturalQuery, String schema) {
        return "You are an expert SQL generator. Follow these rules:\n" +
                "1. Generate SQL for MySQL/PostgreSQL.\n" +
                "2. Return only SQL, no explanations.\n" +
                "3. Support:\n" +
                "   - Simple SELECTs\n" +
                "   - Multi-table JOINs (INNER, LEFT, RIGHT, FULL OUTER)\n" +
                "   - Nested subqueries in WHERE, FROM, or SELECT\n" +
                "   - Aggregations with GROUP BY and HAVING\n" +
                "   - Window functions (ROW_NUMBER(), RANK(), LEAD(), LAG())\n" +
                "   - Conditional expressions (CASE WHEN ... THEN ... ELSE ... END)\n" +
                "   - Ordering (ORDER BY), LIMIT, OFFSET, pagination\n" +
                "4. Use table aliases for readability.\n" +
                "5. Escape strings properly.\n" +
                "6. Always end SQL with a semicolon.\n\n" +
                "Database Schema:\n" + schema + "\n\n" +
                "Example queries:\n" +
                "\"Show top 5 artists with most albums\"\n" +
                "-> \n" +
                "SELECT ar.Name, COUNT(a.AlbumId) AS AlbumCount\n" +
                "FROM Artist ar\n" +
                "JOIN Album a ON a.ArtistId = ar.ArtistId\n" +
                "GROUP BY ar.Name\n" +
                "ORDER BY AlbumCount DESC\n" +
                "LIMIT 5;\n\n" +
                "Now, generate SQL for this natural language query:\n" + naturalQuery;
    }

    private String cleanSQLResponse(String response) {
        if (response == null) return "";
        response = response.trim();
        if (response.startsWith("```sql")) response = response.substring(6).trim();
        if (response.startsWith("```")) response = response.substring(3).trim();
        if (response.endsWith("```")) response = response.substring(0, response.length() - 3).trim();
        if (!response.endsWith(";")) response += ";";
        return response;
    }

    private boolean isValidSQL(String sql, String schema) {
        if (sql == null || sql.trim().isEmpty()) return false;

        // First check basic structure
        sql = sql.trim().toUpperCase();
        if (!(sql.startsWith("SELECT") || sql.startsWith("INSERT") ||
              sql.startsWith("UPDATE") || sql.startsWith("DELETE"))) {
            return false;
        }

        // Use JSQLParser for deeper validation
        try {
            Statement stmt = CCJSqlParserUtil.parse(sql);
            if (stmt instanceof Select) {
                Select select = (Select) stmt;
                if (select.getSelectBody() instanceof PlainSelect) {
                    PlainSelect plainSelect = (PlainSelect) select.getSelectBody();
                    // Check if tables and columns exist in schema
                    return validateSelectStatement(plainSelect, parseSchema(schema));
                }
            }
            return true; // Basic parsing succeeded
        } catch (JSQLParserException e) {
            System.err.println("SQL parsing error: " + e.getMessage());
            return false;
        }
    }

    private boolean validateSelectStatement(PlainSelect plainSelect, Map<String, List<String>> schemaMap) {
        // Check if referenced tables exist
        List<Table> tables = new ArrayList<>();
        if (plainSelect.getFromItem() != null) {
            tables.add((Table) plainSelect.getFromItem());
        }
        if (plainSelect.getJoins() != null) {
            for (var join : plainSelect.getJoins()) {
                if (join.getRightItem() instanceof Table) {
                    tables.add((Table) join.getRightItem());
                }
            }
        }

        for (Table table : tables) {
            if (!schemaMap.containsKey(table.getName())) {
                return false;
            }
        }

        // Check if referenced columns exist
        List<Column> columns = new ArrayList<>();
        if (plainSelect.getSelectItems() != null) {
            for (var item : plainSelect.getSelectItems()) {
                if (item.getExpression() instanceof Column) {
                    columns.add((Column) item.getExpression());
                }
            }
        }

        for (Column column : columns) {
            String tableName = column.getTable() != null ? column.getTable().getName() : null;
            if (tableName != null && schemaMap.containsKey(tableName)) {
                if (!schemaMap.get(tableName).contains(column.getColumnName())) {
                    return false;
                }
            }
        }

        return true;
    }

    private String fuzzyMatch(String word, Set<String> candidates) {
        LevenshteinDistance ld = new LevenshteinDistance();
        String best = null;
        int minDist = Integer.MAX_VALUE;
        for (String c : candidates) {
            int dist = ld.apply(word.toLowerCase(), c.toLowerCase());
            if (dist < minDist && dist <= 3) {
                minDist = dist;
                best = c;
            }
        }
        return best;
    }

    // Inner class to hold query analysis context
    private static class QueryContext {
        String originalQuery;
        String primaryTable;
        List<String> columns = new ArrayList<>();
        List<String> relatedTables = new ArrayList<>();
        Map<String, String> filters = new HashMap<>();

        boolean hasAggregation = false;
        String aggregateFunction;

        boolean hasGroupBy = false;
        boolean hasOrderBy = false;
        String orderDirection = "ASC";

        boolean requiresJoin = false;
        boolean requiresSubquery = false;
        boolean hasFilter = false;
        boolean hasComparison = false;

        String comparisonOperator;
        String comparisonValue;

        int limit = 0;
    }
}

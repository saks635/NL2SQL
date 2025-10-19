# TODO: Rewrite AIQueryService.java

## Tasks
- [ ] Rewrite generateSQL method: Improve Vertex AI prompt and error handling
- [ ] Enhance generateAdvancedSQL: Better query analysis, schema-aware joins and aggregations
- [ ] Update buildAggregationQuery: Select numeric columns properly, handle GROUP BY
- [ ] Update buildJoinQuery: Use foreign keys for accurate JOIN conditions
- [ ] Add pre-validation: Check aggregates and joins against schema
- [ ] Improve schema parsing and fuzzy matching
- [ ] Test with complex queries (joins, aggregations, subqueries)

## Progress
- [x] Plan approved
- [x] Implementation started
- [x] Added imports and constants
- [x] Updated analyzeQuery for better table/column detection
- [x] Fixed compilation issues with QueryHistory model
- [ ] Continue with generateAdvancedSQL method rewrite

#
select * from (select e.*, dense_Rank over(partition by dept_id order by salary desc)) as rnk from emp e) t where rn =2    --Find the second highest salary in each department.

select * from (select emp_name, dept_id, salary ROW_NUMBER over(partition by dept_id order salary desc) as row_number from emp e)


ROW_Number -- 1,2,3,4,5
RANK -  1,2,2,4,5
Dense_RANK -1,2,2,3


select * from (select * , dense_rank orver (partition buy dept_id order  by slary desc)) as rank from emp )rank =2

------


# SQL & Search Engine Interview Questions

> **Note:** Basic SQL questions (Triggers, DELETE vs TRUNCATE, Stored Procedures, etc.) are covered in [DatabaseAndSQL.md](../DatabaseAndSQL.md). This file focuses on advanced search and optimization scenarios.

---

## Q1. Search 3 Words Across Millions of Rows + 100s of Columns (SSE)

### Problem Statement
- **Data volume**: Millions of rows
- **Schema breadth**: 100s of columns to search across
- **Search logic**: Find records where **ALL 3 words exist in ANY combination of columns**
  - Example: If searching for "John", "Product", "Order"
    - Record can have: name="John Smith", category="Product X", status="Pending Order" → ✅ Match
    - Or: description="John's Product", notes="Urgent Order" → ✅ Match
    - Or: all 3 words in same column → ✅ Match
- **Requirement**: Minimum 3 characters trigger search, return matching records in real-time
- **Performance**: Sub-second latency (< 100ms preferred)
- **Challenge**: Searching across 100+ columns for 3 words each is computationally expensive

---

### Why SQL Full-Text Search Does NOT Work For This Requirement

**The Problem:**
- Need to search word1, word2, word3 in ANY of 100+ columns
- SQL Full-Text requires: 3 CONTAINS() calls × 100 columns = **300 column scans per row**
- **Result: 1-3 seconds for 1M rows** ❌

**Why Compromise Approaches Fail:**
1. **Index all 100 columns**: Creates GB-sized index, still slow
2. **Index only 10 key columns**: Fast, but MISSES results in other 90 columns ❌
3. **LIKE with wildcards**: Prevents index usage, full table scans ❌
4. **Hybrid with filtering**: Still 100-300ms (unacceptable for real-time search)

**Conclusion: SQL is NOT viable for this use case.** ❌

---

### The ONLY Viable Solution: Elasticsearch (NoSQL)

#### Why Elasticsearch is Better for This Use Case:

| Metric | SQL Full-Text | Elasticsearch |
|--------|--------------|---------------|
| **Search Latency** | 100-500ms | 10-50ms |
| **Relevance Scoring** | ❌ Limited | ✅ Advanced |
| **Fuzzy Matching** | Partial | ✅ Excellent |
| **Scale Limit** | ~50-100M rows | ✅ Billions |
| **100+ Columns** | ❌ Indexing expensive | ✅ Easy to index all |
| **Real-time Sync** | ❌ Batch only | ✅ Streaming possible |
| **Aggregations** | ❌ Complex | ✅ Built-in |

#### Implementation:

```javascript
// Index mapping: Store and search across all columns
PUT /products
{
  "settings": {
    "number_of_shards": 3,
    "number_of_replicas": 1,
    "analysis": {
      "analyzer": {
        "standard_with_autocomplete": {
          "type": "custom",
          "tokenizer": "standard",
          "filter": ["lowercase", "edge_ngram"]
        }
      }
    }
  },
  "mappings": {
    "properties": {
      "id": { "type": "keyword" },
      "name": { "type": "text", "analyzer": "standard_with_autocomplete" },
      "description": { "type": "text", "analyzer": "standard_with_autocomplete" },
      "category": { "type": "text" },
      "tags": { "type": "text" },
      "status": { "type": "keyword" },
      "created_at": { "type": "date" }
      // ... 100+ more fields, all searchable
    }
  }
}

// Bulk index 1M+ records
POST _bulk
{ "index": { "_index": "products", "_id": "1" } }
{ "id": 1, "name": "Product A", "description": "...", ... }
{ "index": { "_index": "products", "_id": "2" } }
{ "id": 2, "name": "Product B", "description": "...", ... }
```

```javascript
// Search 3 words in ANY combination of 100+ columns
// Using multi_match: searches for word1, word2, word3 across ALL fields

GET /products/_search
{
  "query": {
    "bool": {
      "must": [
        {
          "multi_match": {
            "query": "word1",
            "fields": [
              "name", "description", "category", "tags", "manufacturer", "sku", "model",
              "location", "comments", "notes", "col11", "col12", ... "col100"  // ALL 100+ columns
            ],
            "type": "best_fields",  // Pick best matching field
            "minimum_should_match": 1  // Match in at least 1 field
          }
        },
        {
          "multi_match": {
            "query": "word2",
            "fields": ["name", "description", "category", "tags", "manufacturer", "sku", ...],
            "type": "best_fields"
          }
        },
        {
          "multi_match": {
            "query": "word3",
            "fields": ["name", "description", "category", "tags", "manufacturer", "sku", ...],
            "type": "best_fields"
          }
        }
      ]
    }
  },
  "size": 100,
  "from": 0,
  "sort": [
    { "_score": { "order": "desc" } },
    { "created_at": { "order": "desc" } }
  ]
}
```

**Response: 10-30ms (regardless of 100 columns or 1M rows)**

---

#### Elasticsearch Advantages for "Any Word in Any Column" Requirement:

✅ **Efficient Indexing**: All 100+ columns can be indexed without performance penalty  
✅ **Fast Multi-field Search**: `multi_match` query natively handles this  
✅ **Relevance Tuning**: Can weight which columns match better  
✅ **Scales Linearly**: Performance same whether 1M or 100M rows  
✅ **Substring Matching**: Minimum 3 characters works natively with tokenizers

---

### Comparison: SQL vs Elasticsearch

| Factor | SQL Full-Text | Elasticsearch |
|--------|--------------|---------------|
| **Latency (1M rows, 100+ columns)** | 1-3 seconds ❌ | 20-30ms ✅ |
| **Latency (10M rows, 100+ columns)** | 10-30 seconds ❌ | 30-50ms ✅ |
| **Latency (100M+ rows, 100+ columns)** | Minutes ❌ | 50-100ms ✅ |
| **Search all 100+ columns** | ❌ Impractical (index too large) | ✅ Native support |
| **Setup Complexity** | Simple | Medium (infra needed) |
| **Maintenance** | Low | Medium (backups, replication) |
| **Cost** | Low (SQL only) | Medium (ES cluster) |
| **Fuzzy Search (typo tolerance)** | Limited | ✅ Excellent |
| **Wildcard Search (3+ chars)** | ✅ Prefix only | ✅ Works perfectly |
| **Relevance Scoring** | Basic | ✅ Advanced |
| **Multi-column search efficiency** | ❌ Very slow | ✅ Optimized |

---

### SSE Decision Framework

**Your Specific Case: 3 words in ANY column of 100+ columns searching millions of rows**

#### ❌ SQL Full-Text is NOT Practical Because:

1. **Index All 100 Columns**: 
   - Creates GB-sized index
   - Each CONTAINS() call scans 100 columns
   - 3 CONTAINS clauses = 300 column scans per row
   - **Result: 1-3 seconds for 1M rows** ❌

2. **Index Only 10 Key Columns** (compromise):
   - Fast (100-300ms for 1M rows)
   - **But MISSES results in other 90 columns** ❌
   - User expects to search ALL columns

3. **Scaling Beyond 10M rows**:
   - 10-30 seconds per query
   - Unacceptable for user-facing search

#### ✅ Elasticsearch is THE Right Choice Because:

1. **Index All 100+ Columns**: Native support, no performance penalty
2. **multi_match query**: Designed for this exact use case
3. **Performance**: 20-30ms regardless of column count or row volume
4. **Substring matching**: 3-character minimum works perfectly
5. **Scalability**: Linear scaling (10M, 100M, 1B rows = same latency)

---

### Bottom Line Recommendation

**For your specific requirement (3 words in ANY of 100+ columns across millions of rows):**

| SQL Full-Text | ❌ NOT VIABLE |
|---|---|
| Index all 100 columns | Creates GB index, scans 300+ times per row |
| Index only 10 columns | Misses results in 90 columns |
| Performance at scale | 1-3 seconds (unacceptable for real-time search) |

| Elasticsearch | ✅ THE ONLY SOLUTION |
|---|---|
| Index all 100+ columns | Efficient, no performance penalty |
| 3-word search | 20-30ms for ANY column combination |
| Scales infinitely | Same latency for 1M, 10M, 100M rows |

---

---

### Real-World Implementation Strategy

#### Architect for 1M+ rows with 100+ columns:

```
Database (SQL Server)
    ↓ (CDC/Kafka)
Elasticsearch Cluster
    ↓
Application
    ├─ Try ES first (primary)
    └─ Fallback to SQL if ES down
```

#### Scaling Approach:

1. **Phase 1 (0-10M rows)**: Use SQL Full-Text
2. **Phase 2 (10-50M rows)**: Migrate to Elasticsearch
3. **Phase 3 (50M+ rows)**: Elasticsearch with sharding

```java
@Service
public class SearchService {
    
    // Try Elasticsearch first (fast)
    public List<Product> search(String keyword, int page) {
        try {
            return elasticsearchService.search(keyword, page);  // ~20ms
        } catch (Exception e) {
            // Fallback to SQL if ES fails
            return sqlFullTextService.search(keyword, page);  // ~200ms
        }
    }
}
```

---

### SSE Interview Answer

```
"For searching 3+ words in ANY column of 100+ columns across millions of rows:

DIRECT ANSWER: SQL Full-Text is NOT viable. Use Elasticsearch ONLY.

WHY SQL FAILS:
- To search all 100 columns with AND logic between 3 words
- Requires 3 CONTAINS() × 100 columns = 300 column scans per row
- Result: 1-3 seconds for 1M rows (unacceptable)
- Compromise: Index only 10 columns = MISSES results in other 90

ELASTICSEARCH SOLUTION:
- multi_match query: Searches all 100+ columns in single query
- Performance: 20-30ms (regardless of column count or volume)
- Built for this exact use case
- Substring matching works natively with tokenizers

ARCHITECTURE:
  PostgreSQL/MySQL (source of truth)
           ↓
  Change Data Capture (Logstash/Kafka)
           ↓
    Elasticsearch (search engine)
           ↓
  User Search (20-30ms response)

KEY ADVANTAGES:
✅ No index size penalty for 100+ columns
✅ Linear scaling (1M, 10M, 100M rows = same latency)
✅ Fuzzy matching (typo tolerance)
✅ Advanced relevance scoring
✅ Real-time updates possible

CONCLUSION: 'SQL cannot handle this. Elasticsearch is mandatory.'"
```

---

## Q2. How to Sync DB → Elasticsearch?

### Method 1: Change Data Capture (CDC) with Kafka (Recommended)

```
SQL Server → Debezium CDC → Kafka → Kafka Connect → Elasticsearch
```

```java
// Kafka Consumer syncs to Elasticsearch
@KafkaListener(topics = "db.products")
public void syncToElasticsearch(ChangeEvent event) {
    if (event.getOperation() == "INSERT" || event.getOperation() == "UPDATE") {
        esClient.index(new IndexRequest("products")
            .id(event.getId())
            .source(event.getData()));
    } else if (event.getOperation() == "DELETE") {
        esClient.delete(new DeleteRequest("products", event.getId()));
    }
}
```

### Method 2: Scheduled Batch Sync

```java
@Scheduled(fixedRate = 60000)  // Every minute
public void syncChangedRecords() {
    List<Product> changed = productRepo.findByModifiedAtAfter(lastSyncTime);
    
    BulkRequest bulkRequest = new BulkRequest();
    for (Product p : changed) {
        bulkRequest.add(new IndexRequest("products")
            .id(p.getId())
            .source(objectMapper.writeValueAsString(p)));
    }
    
    esClient.bulk(bulkRequest, RequestOptions.DEFAULT);
    lastSyncTime = LocalDateTime.now();
}
```

### Method 3: Application-Level Dual Write

```java
@Transactional
public void saveProduct(Product product) {
    // Write to SQL
    productRepository.save(product);
    
    // Write to Elasticsearch
    elasticsearchRepository.save(product);
}
```

---

## Q3. How will you sync SQL DB with Elasticsearch?

### Answer
1. **Change Data Capture (CDC)**: Use CDC tools like Debezium to capture real-time changes in SQL and sync them to Elasticsearch.
2. **Event-Driven Architecture**: Publish database changes to a message broker (e.g., Kafka) and consume them to update Elasticsearch.
3. **Batch Sync**: Periodically export data from SQL and bulk index it into Elasticsearch for non-real-time use cases.

---

## Q4. What happens if your search engine goes down?

### Answer
1. **Fallback Strategy**: Use SQL full-text search as a degraded mode.
2. **Graceful Degradation**: Inform users about limited search functionality.
3. **Circuit Breaker**: Implement a circuit breaker to prevent cascading failures.

---

## Q5. How do you ensure data consistency between DB and search index?

### Answer
1. **Eventual Consistency**: Accept slight delays in syncing data.
2. **Versioning**: Use version numbers to detect and resolve conflicts.
3. **Periodic Reconciliation**: Schedule jobs to compare and fix discrepancies.

---

## Q6. Your API latency increased from 200ms → 3 seconds. How do you systematically troubleshoot at scale?

👉 **SSE-level systematic debugging approach**

### Answer: Multi-Layer Troubleshooting Methodology

#### 1. **Establish a Baseline & Metrics Dashboard** (First 5 minutes)
```
- API Response Time: 200ms baseline → 3s (15x increase)
- Identify which endpoints are affected
- Check if it's consistent or intermittent
- Examine error rates and exception patterns
```

#### 2. **Application Layer Analysis**
```java
// Step 1: Monitor thread pool saturation
ExecutorService pool = Executors.newFixedThreadPool(20, new ThreadFactory() {
    public Thread newThread(Runnable r) {
        Thread t = new Thread(r);
        t.setName("API-Worker-" + t.getId());
        return t;
    }
});

// Step 2: Check for thread contention
ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
long[] deadlockedThreads = threadBean.findDeadlockedThreads();
if (deadlockedThreads != null) {
    System.out.println("DEADLOCK DETECTED: " + deadlockedThreads.length + " threads");
    // Get thread info
    ThreadInfo[] threadInfos = threadBean.getThreadInfo(deadlockedThreads);
}

// Step 3: Use async profiling to detect hot spots
// jvm: -XX:+UnlockDiagnosticVMOptions -XX:+TraceClassLoading -XX:+LogCompilation
```

#### 3. **Database Query Performance Analysis**
```sql
-- Check slow query log (MySQL)
SELECT * FROM mysql.slow_log WHERE query_time > 1.0;

-- Enable query logging on PostgreSQL
SET log_min_duration_statement = 1000;  -- Log queries > 1 second

-- Analyze execution plan
EXPLAIN (ANALYZE, BUFFERS) 
SELECT * FROM orders o 
WHERE o.created_at BETWEEN NOW() - INTERVAL '1 day' AND NOW();

-- Check for missing indexes or sequential scans
SELECT 
    schemaname, 
    tablename, 
    seq_scan, 
    seq_tup_read / NULLIF(seq_scan, 0) AS avg_tuples_per_scan
FROM pg_stat_user_tables 
WHERE seq_scan > 1000 
ORDER BY seq_scan DESC;
```

#### 4. **System Resource Monitoring**
```bash
# CPU and Memory profiling
top -b -n 1 | head -20

# Check for IO bottlenecks
iostat -x 1 5

# Check network latency
iperf -c <database_host> -t 10

# Java heap analysis
jstat -gc -h10 <pid> 1000

# Thread dump and lock analysis
jstack <pid> > thread_dump.txt
# Look for BLOCKED threads waiting on locks
```

#### 5. **Network & Dependency Analysis**
```java
// Implement circuit breaker pattern with timeout monitoring
CircuitBreaker circuitBreaker = CircuitBreaker.of("externalService", 
    CircuitBreakerConfig.custom()
        .failureRateThreshold(50)
        .slowCallRateThreshold(50)
        .slowCallDurationThreshold(Duration.ofSeconds(2))
        .build()
);

// Distributed tracing with OpenTelemetry
Tracer tracer = OpenTelemetry.getGlobalTracer("api");
Span span = tracer.spanBuilder("query_database")
    .setAttribute("query", "SELECT * FROM orders")
    .startSpan();

try (Scope scope = span.makeCurrent()) {
    // Database call with tracing
    ResultSet rs = stmt.executeQuery();
} catch (Exception e) {
    span.recordException(e);
    span.setStatus(StatusCode.ERROR, "Query failed");
} finally {
    span.end();
}
```

#### 6. **Diagnosis Decision Tree**

```
API Latency Issue (200ms → 3s)
│
├─→ Is Application CPU at 100%?
│   ├─ YES: Check for infinite loops or GC pauses
│   │   └─ jstat -gcutil or jcmd GC.log_level=debug
│   └─ NO: Proceed to next step
│
├─→ Is Database connection pool exhausted?
│   ├─ YES: Increase pool size or identify connection leaks
│   │   └─ SELECT COUNT(*) FROM information_schema.processlist;
│   └─ NO: Proceed to next step
│
├─→ Is a specific query slow?
│   ├─ YES: Analyze execution plan, add indexes, optimize query
│   │   └─ EXPLAIN ANALYZE
│   └─ NO: Proceed to next step
│
├─→ Are external service calls hanging?
│   ├─ YES: Reduce timeout, implement fallback, alert on-call
│   │   └─ Circuit breaker with shorter timeout
│   └─ NO: Check gc/memory
│
└─→ Is there a Memory leak or GC pause?
    ├─ YES: Heap dump analysis, identify retained objects
    │   └─ jmap -dump:live,format=b,file=heap.bin <pid>
    └─ NO: Check network/infrastructure issues
```

#### 7. **Real-World Investigation Examples**

**Scenario A: Connection Pool Exhaustion**
```java
// Symptoms: Sudden latency spike, then gradual degradation
// Cause: Connection not being closed in exception path

// Anti-pattern
public List<User> getUsers() {
    Connection conn = pool.getConnection();
    try {
        ResultSet rs = conn.createStatement().executeQuery("SELECT * FROM users");
        return processUsers(rs);
    } catch (Exception e) {
        // BUG: Connection never closed on exception!
        throw e;
    }
    // BUG: Connection never closed on success!
}

// Fixed pattern
public List<User> getUsers() {
    try (Connection conn = pool.getConnection();
         Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery("SELECT * FROM users")) {
        return processUsers(rs);
    }
}
```

**Scenario B: N+1 Query Problem**
```java
// Symptoms: DB shows 10,000 slow queries in 1 second
// Cause: Fetching users then querying per-user orders

// Anti-pattern
List<User> users = userRepository.findAll();  // 1 query
for (User user : users) {
    List<Order> orders = orderRepository.findByUserId(user.getId());  // 1000 queries!
}

// Fixed with JOIN
SELECT u.*, o.* FROM users u 
LEFT JOIN orders o ON u.id = o.user_id;

// Or in Java with batch fetching
List<User> users = userRepository.findAllWithOrders();  // 1 optimized query
```

**Scenario C: GC Pause**
```bash
# Symptoms: Occasional spike to 3s, then back to 200ms
# Cause: Full GC pause under memory pressure

# Add JVM flags for monitoring
-XX:+PrintGCDetails -XX:+PrintGCTimeStamps -XX:+PrintGCDateStamps
-XX:+PrintGCApplicationStoppedTime
-Xloggc:/var/log/gc.log

# Response: Use lower latency GC
-XX:+UseG1GC -XX:MaxGCPauseMillis=100
```

#### 8. **Preventive Monitoring Setup**
```
Critical Metrics to Monitor:
├─ API latency (p50, p95, p99)
├─ Database query time (per-query breakdown)
├─ Connection pool utilization
├─ JVM heap memory & GC time
├─ Thread count & deadlocks
├─ CPU usage per process
├─ External service call latency
├─ Error rate & exception types
└─ Cache hit/miss ratio

Tools: Prometheus + Grafana, DataDog, New Relic, or ELK Stack
```

#### 9. **Correlation Analysis**
Look for patterns:
- Did latency spike correlate with a deployment?
- Did it coincide with data growth milestone (10M rows → 100M)?
- Did it happen after adding a new external API call?
- Did it correlate with business spike (peak traffic)?

### Key SSE Competencies Demonstrated:
✅ Systematic troubleshooting methodology
✅ Understanding of multi-layer architecture
✅ Ability to use profiling & monitoring tools
✅ Database optimization techniques
✅ JVM internals and GC management
✅ Distributed tracing and observability
✅ Pattern recognition and root-cause analysis
✅ Preventive monitoring and alerting strategy

---

## Q7. How do you optimize a query on a huge table?

### Answer
1. **Proper Indexing**: Create indexes on frequently queried columns.
2. **Query Rewriting**: Simplify queries to reduce complexity.
3. **Partitioning**: Divide the table into smaller, manageable parts.
4. **Materialized Views**: Precompute and store results for complex queries.

---

## Q8. Explain caching strategy for search.

### Answer
1. **Where to Use Cache**: Cache frequently accessed queries at the application or database level.
2. **Cache Invalidation**: Use strategies like time-based expiration or event-driven invalidation.
3. **Tools**: Use caching tools like Redis or Memcached for high-performance caching.

---

## Q9. Full-Database Search: How do you search for 3 specific words across 100+ columns and millions of rows without a catastrophic full table scan?

### Answer
1. **Full-Text Indexing**: Use full-text indexing to enable efficient searching across multiple columns.
2. **Column Selection**: Identify and index only the columns that are frequently searched.
3. **Query Optimization**: Use `CONTAINS` or `FREETEXT` for full-text search instead of `LIKE`.
4. **Search Engine**: For large-scale data, consider using Elasticsearch or Apache Solr.

---

## Q10. Identifying Bottlenecks: A query that used to take 1 second now takes 30. How do you use EXPLAIN or execution plans to find the culprit?

### Answer
1. **Analyze Execution Plan**: Look for table scans, missing indexes, or expensive operations.
2. **Check Statistics**: Ensure table and index statistics are up-to-date.
3. **Resource Bottlenecks**: Check for IO, CPU, or memory constraints.
4. **Query Rewriting**: Simplify or rewrite the query to improve performance.

---

## Q11. Multi-Join Slowdown: You have a 7-table join on a table with 50 million rows. How do you optimize the join order or use indexing to fix it?

### Answer
1. **Indexing**: Ensure indexes exist on join keys.
2. **Join Order**: Start with the smallest tables and filter early.
3. **Partitioning**: Partition large tables to reduce join complexity.
4. **Materialized Views**: Precompute joins for frequently accessed data.

---

## Q12. Recursive Hierarchy: How do you find all sub-categories in a 10-level deep organizational chart using a single recursive query?

### Answer
1. **Recursive CTE**: Use a Common Table Expression (CTE) for recursive queries.
2. **Indexing**: Index the parent-child relationship column.
3. **Depth Limitation**: Add a depth limit to prevent infinite recursion.

---

## Q13. Window Function Bloat: Using RANK() over millions of rows is causing memory overflows. How do you partition the processing?

### Answer
1. **Partitioning**: Use `PARTITION BY` to divide data into smaller chunks.
2. **Batch Processing**: Process data in smaller batches.
3. **Materialized Views**: Precompute results for frequently used queries.

---

## Q14. Deadlock Resolution: High-frequency updates to the same row are causing deadlocks. How do you implement retry logic or change isolation levels?

### Answer
1. **Retry Logic**: Implement retry mechanisms with exponential backoff.
2. **Transaction Ordering**: Ensure consistent ordering of transactions.
3. **Isolation Levels**: Use `READ COMMITTED` or `SNAPSHOT` isolation levels to reduce contention.

---

## Q15. Duplicate Elimination: A bug caused 1 million duplicate records in a table with no primary key. How do you delete them efficiently?

### Answer
1. **Row Numbering**: Use `ROW_NUMBER()` to identify duplicates.
2. **Temporary Table**: Insert distinct rows into a temporary table and replace the original.
3. **Batch Deletion**: Delete duplicates in smaller batches to avoid locking.

---

## Q16. Time-Series Aggregation: You need to calculate a moving average of stock prices over 5 years (millions of data points). What’s the most efficient approach?

### Answer
1. **Window Functions**: Use `AVG()` with `OVER (PARTITION BY)` for moving averages.
2. **Pre-Aggregation**: Aggregate data at a higher granularity (e.g., daily).
3. **Indexing**: Index the time column for faster access.

---

## Q17. Index Selectivity: Why would the database ignore your index on a "Status" column with only 3 possible values (High, Med, Low) across 10M rows?

### Answer
1. **Low Selectivity**: The index is not selective enough to be useful.
2. **Full Table Scan**: The optimizer may choose a full table scan instead.
3. **Solution**: Combine the column with another column in a composite index.

---

## Q18. Pagination at Scale: Why does OFFSET 1000000 become extremely slow, and how do you implement "Keyset Pagination" instead?

### Answer
1. **Keyset Pagination**: Use a WHERE clause with indexed columns to fetch the next set of rows.
2. **Avoid OFFSET**: OFFSET requires scanning all preceding rows.
3. **Indexing**: Ensure proper indexing on the columns used for pagination.

---

## Q19. JSON in SQL: You have millions of semi-structured JSON blobs in a PostgreSQL column. How do you query specific keys efficiently?

### Answer
1. **JSONB Indexing**: Use GIN indexes on JSONB columns.
2. **Query Optimization**: Use `jsonb_path_ops` for faster key lookups.
3. **De-Normalization**: Extract frequently queried fields into separate columns.

---

## Q20. Partition Pruning: You partitioned a table by Year. Why is a query for a specific date range still scanning all partitions?

### Answer
1. **Query Optimization**: Ensure the query includes the partition key.
2. **Statistics**: Update partition statistics for better query planning.
3. **Partition Elimination**: Verify that the database supports partition pruning.

---

## Q24. Subquery vs. Join: When does a nested subquery perform better than a join for identifying "customers who never placed an order"?

### Answer
1. **Small Data Sets**: Subqueries can be faster for small datasets.
2. **Indexing**: Ensure proper indexing on the subquery columns.
3. **Query Simplification**: Subqueries can simplify logic for certain use cases.

---

## Q25. Large Batch Deletes: Deleting 5 million old logs in one transaction is locking the table for minutes. How do you "chunk" the delete?

### Answer
1. **Batch Deletion**: Delete rows in smaller batches (e.g., 10,000 rows at a time).
2. **Indexing**: Index the column used in the WHERE clause.
3. **Partitioning**: Drop entire partitions if applicable.

---

## Q26. Wildcard Performance: A user searches for %text%. How do you optimize this when standard B-Tree indexes don't support leading wildcards?

### Answer
1. **Full-Text Search**: Use full-text indexing for wildcard searches.
2. **Reverse Indexing**: Create a reverse index for leading wildcard searches.
3. **Search Engine**: Use Elasticsearch for advanced wildcard queries.

---

## Q27. Composite Index Order: You have an index on (last_name, first_name). Why does searching by first_name alone not use it?

### Answer
1. **Index Order**: Composite indexes are ordered; the first column must be queried.
2. **Solution**: Create a separate index on `first_name` if needed.
3. **Query Optimization**: Rewrite queries to include `last_name`.

---

## Q28. CTE vs. Temp Tables: When should you use a Common Table Expression (CTE) versus a physical Temporary Table for complex data processing?

### Answer
1. **CTE**: Use for short-lived queries and better readability.
2. **Temporary Table**: Use for large datasets or when reusing data multiple times.
3. **Performance**: Temporary tables can be faster for complex operations.

---

## Q29. Hot Storage Management: 90% of your queries hit data from the last 30 days. How do you move older data to "cold" storage without breaking the app?

### Answer
1. **Partitioning**: Partition data by date and move older partitions to cold storage.
2. **Data Archiving**: Use tools like AWS Glacier for archiving.
3. **Query Routing**: Route queries to the appropriate storage layer.

---

## Q30. Unused Index Overhead: You have 50 indexes on one table. How does this impact your INSERT and UPDATE performance?

### Answer
1. **Write Overhead**: Each index must be updated during INSERT/UPDATE operations.
2. **Index Cleanup**: Drop unused indexes to improve performance.
3. **Monitoring**: Use database tools to identify unused indexes.

---

## Q31. Constraint Validation: You need to add a NOT NULL constraint to a column with 100M rows without taking the database offline. How?

### Answer
1. **Add Default Value**: Add a default value to the column.
2. **Batch Updates**: Update rows in smaller batches to avoid locking.
3. **Online DDL**: Use online schema changes if supported by the database.

---

## Q32. What is the difference between pessimistic and optimistic locking in SQL databases?

### Answer
1. **Pessimistic Locking**: Assumes conflicts will occur. It locks the data when it is read, preventing others from modifying it until the lock is released.
2. **Optimistic Locking**: Assumes conflicts are rare. It allows multiple transactions to access the data but checks for conflicts before committing.

---

## Q33. What is the difference between a clustered and non-clustered index?

### Answer
1. **Clustered Index**: Determines the physical order of data in a table. There can be only one clustered index per table.
2. **Non-Clustered Index**: A separate structure from the data table that references the data. A table can have multiple non-clustered indexes.

---

## Q34. What is the difference between SQL Server, PostgreSQL, and Elasticsearch?

### Answer
1. **SQL Server**: A relational database management system by Microsoft. It uses T-SQL as its query language.
2. **PostgreSQL**: An open-source relational database system that uses SQL. It is known for its extensibility and compliance with standards.
3. **Elasticsearch**: A distributed search and analytics engine. It is used for full-text search, structured search, and analytics. It stores data in JSON format and is schema-free.

---

## Q35. High Cardinality: How do you store and query 10 million unique user IDs in a way that doesn't overwhelm memory during aggregations?

### Answer
1. **Distributed Aggregations**: Use distributed databases like Apache Cassandra or MongoDB with sharding by user ID.
2. **Approximate Algorithms**: Use HyperLogLog for cardinality estimation instead of exact counting.
3. **Stream Processing**: Use Apache Kafka + Spark Streaming for real-time aggregations without loading all data into memory.
4. **Indexing Strategy**: Create composite indexes on user ID + activity timestamp.

### Example: HyperLogLog in Redis
```
PFADD approx_users user1 user2 user3 ... user10M
PFCOUNT approx_users  -- Returns estimated count, minimal memory
```

---

## Q36. Sharding Hotspots: Your "active users" all fall into the same shard, causing one server to crash while others sit idle. How do you re-balance?

### Answer
1. **Consistent Hashing**: Implement consistent hashing to distribute load more evenly.
2. **Dynamic Sharding**: Use range-based sharding with dynamic splits when a shard gets too large.
3. **Re-sharding Strategy**: 
   - Create new shards during off-peak hours
   - Migrate data gradually using a "double-write" pattern
   - Verify data consistency before cutover
4. **Monitoring**: Set up alerts for shard size and request volume imbalances.

### SQL Example: Re-sharding Migration
```sql
-- Step 1: Create new shard
-- CREATE TABLE users_shard_2 (LIKE users_shard_1);

-- Step 2: Dual-write (application-level)
INSERT INTO users_shard_1 ... 
INSERT INTO users_shard_2 ...  -- If shard_id >= threshold

-- Step 3: Backfill old data
INSERT INTO users_shard_2 
SELECT * FROM users_shard_1 
WHERE user_id >= 5000000;

-- Step 4: Switch routing and verify
SELECT COUNT(*) FROM users_shard_2;
```

---

## Q37. Eventual Consistency: A user updates their profile, but doesn't see the change immediately after a refresh. How do you explain this in NoSQL?

### Answer
1. **CAP Theorem**: NoSQL databases prioritize Availability and Partition tolerance over strong Consistency.
2. **Read-Your-Writes**: Route read requests to the primary replica immediately after writes.
3. **Session Consistency**: Maintain client session affinity to ensure users see their own updates.
4. **Conflict Resolution**: Use versioning (e.g., Last-Write-Wins, Vector Clocks) to resolve conflicts.

### MongoDB Example: Read Preference
```javascript
// Write to primary, read from primary immediately
db.users.insertOne(
  { _id: 123, name: "John" },
  { writeConcern: { w: 1 } }
);

// Read from primary to ensure you see your write
db.users.findOne(
  { _id: 123 },
  { readPreference: "primary" }
);
```

---

## Q38. Document vs. Columnar: When would you choose Cassandra over MongoDB for a logging system with 1 billion entries?

### Answer

| Aspect | MongoDB | Cassandra |
|--------|---------|-----------|
| **Write Speed** | ~10K writes/sec | ~1M writes/sec |
| **Consistency** | Strong by default | Eventual |
| **Time-Series Optimization** | Not optimized | Optimized for time-series |
| **Compression** | Document-level | Column-level (better for logs) |
| **Query Flexibility** | High | Limited (requires pre-defined schema) |

**Answer**: Choose **Cassandra** for logging systems because:
- Massive write throughput supports 1B+ entries
- Column-oriented storage compresses repetitive log fields (level, service_name)
- Immutable log entries don't need update flexibility
- Built-in TTL automatically deletes old logs

### Cassandra Example
```sql
CREATE TABLE logs (
  service_name TEXT,
  timestamp BIGINT,
  log_level TEXT,
  message TEXT,
  PRIMARY KEY ((service_name), timestamp)
) WITH CLUSTERING ORDER BY (timestamp DESC)
  AND DEFAULT_TIME_TO_LIVE = 2592000;  -- 30 days
```

---

## Q39. The 2GB File Barrier: You hit the physical file size limit for your NoSQL data store. How do you split files without application downtime?

### Answer
1. **Sharding**: Split data across multiple MongoDB instances before hitting the limit.
2. **Compaction**: Run background compaction to reclaim space.
3. **Partitioning by Date**: Archive old data to separate instances/views.
4. **Live Migration**:
   - Run replica node with new shard key
   - Dual-write new data to both instances
   - Backfill historical data
   - Switch traffic and decommission old shard

### MongoDB Sharding
```javascript
// Enable sharding
sh.enableSharding("logs_db");

// Shard collection by date
sh.shardCollection("logs_db.activity", 
  { "date": 1, "user_id": 1 }
);

// Automatically splits chunks when they exceed 64MB
```

---

## Q40. Flexible Schema Mess: 10 different versions of a "User" document exist in your database. How do you handle "Schema Versioning" in the app layer?

### Answer
1. **Version Field**: Add a `schema_version` field to each document.
2. **Migration Pipeline**: Use application code to migrate documents during reads (lazy migration).
3. **Bulk Migration**: Run batch jobs during maintenance windows.
4. **Backward Compatibility**: Keep old code working while supporting new schema.

### MongoDB Example
```javascript
// Add version field
db.users.updateMany(
  { schema_version: { $exists: false } },
  { $set: { schema_version: 1 } }
);

// Application-level migration
function migrateUserDocument(user) {
  if (user.schema_version === 1) {
    // Migrate from v1 to v2
    user.profile = {
      firstName: user.firstName,
      lastName: user.lastName
    };
    delete user.firstName;
    delete user.lastName;
    user.schema_version = 2;
  }
  return user;
}

// Lazy migration on read
db.collection('users').findOne({ _id }, (err, user) => {
  user = migrateUserDocument(user);
  // Use migrated user
});
```

---

## Q41. Graph Relationships: How do you find "friends of friends" across 1 million users in a social network without 100 sequential lookups?

### Answer
1. **Graph Database**: Use Neo4j or similar for efficient relationship traversal.
2. **Batch Query**: Load entire friend list with one query instead of sequential lookups.
3. **Caching**: Cache frequently accessed friend lists in Redis.
4. **Materialized Paths**: Pre-compute and store relationships.

### Neo4j Example
```cypher
-- Find friends of friends (depth 2) efficiently
MATCH (user:User {id: 1})
  -[:FRIEND_OF*1..2]-> (fof:User)
WHERE fof.id <> 1
RETURN DISTINCT fof, 
       CASE WHEN (user)-[:FRIEND_OF]->(fof) THEN 1 ELSE 2 END as depth
LIMIT 100;
```

### SQL Approach (Workaround)
```sql
-- Use recursive CTE to traverse relationships
WITH RECURSIVE friend_hierarchy AS (
  SELECT friend_id, 1 as degree
  FROM friendships
  WHERE user_id = 1
  
  UNION ALL
  
  SELECT f.friend_id, fh.degree + 1
  FROM friendships f
  JOIN friend_hierarchy fh ON f.user_id = fh.friend_id
  WHERE fh.degree < 2
)
SELECT DISTINCT friend_id FROM friend_hierarchy;
```

---

## Q42. Write-Heavy Workloads: Your app is receiving 100,000 requests per second. Which NoSQL configuration ensures no data is lost?

### Answer
1. **Write Acknowledge Level**: Set `writeConcern: { w: "majority" }` to ensure data is written to majority of replicas.
2. **Replication Factor**: Use RF=3 (replicate to 3 servers minimum).
3. **Batch Writes**: Batch incoming writes before persisting.
4. **Message Queue**: Use Kafka to buffer writes and prevent data loss.
5. **Disk Sync**: Enable `fsync` to ensure durability.

### MongoDB Configuration
```javascript
// Connection with majority write concern
const client = new MongoClient(uri, {
  writeConcern: { w: "majority", j: true, wtimeout: 5000 },
  readPreference: "primary"
});

// Batch writes for high throughput
const bulkOps = [];
for (let i = 0; i < 100000; i++) {
  bulkOps.push({
    insertOne: { document: { data: i } }
  });
}
db.collection('events').bulkWrite(bulkOps);
```

---

## Q43. CAP Theorem Trade-offs: In a network partition, do you choose Availability (let users read old data) or Consistency (show error)?

### Answer

| System | Partition Handling | Trade-off |
|--------|-------------------|-----------|
| **CP (Consistency + Partition)** | Read-only or errors | Banking systems (no stale data) |
| **AP (Availability + Partition)** | Serve stale data | Social media (eventual consistency OK) |

**Decision Tree**:
- **Banking/Payments**: Choose **CP** - Show error if data isn't fresh
- **Social Media**: Choose **AP** - Serve stale posts/comments
- **E-commerce**: Choose **AP** with eventual reconciliation

### Implementation
```python
# CP: Reject request if data isn't fresh
def get_user_balance(user_id):
  try:
    balance = db.read_majority_quorum(user_id)
    return balance
  except QuorumUnavailable:
    raise "Service temporarily unavailable"

# AP: Serve from any replica
def get_user_feed(user_id):
  # May have stale data, but always responsive
  feed = db.read_from_any_replica(user_id)
  return feed
```

---

## Q44. Secondary Index Bloat: Adding 10 secondary indexes in MongoDB is slowing down writes by 400%. How do you optimize?

### Answer
1. **Remove Unused Indexes**: Use `db.collection.aggregate([{$indexStats: {}}])` to find unused indexes.
2. **Composite Indexes**: Combine multiple single-field indexes into one composite index.
3. **Sparse Indexes**: Only index documents that contain the field.
4. **Partial Indexes**: Only index documents matching a query filter.
5. **Background Indexing**: Build indexes in background thread during off-peak hours.

### MongoDB Example
```javascript
// Check index stats
db.users.aggregate([
  { $indexStats: {} }
]);

// Use partial index (only for active users)
db.users.createIndex(
  { email: 1 },
  { partialFilterExpression: { active: true } }
);

// Use sparse index (skip nulls)
db.users.createIndex(
  { phone: 1 },
  { sparse: true }
);

// Combine into composite index
db.users.dropIndex("email_1");
db.users.dropIndex("status_1");
db.users.createIndex({ email: 1, status: 1 });

// Build in background
db.users.createIndex(
  { name: 1 },
  { background: true }
);
```

---

## Q45. Denormalization for Speed: Why would you store a user's name in every single "Comment" document instead of linking to a User table?

### Answer
1. **Avoiding Joins**: Eliminates need for expensive JOIN operation on read.
2. **Single Query Performance**: Read entire comment with user info in one lookup.
3. **Scalability**: In distributed systems, joins across shards are costly.
4. **Trade-off**: Costs extra storage and requires synchronization on user updates.

### MongoDB Example
```javascript
// ❌ SLOW: Normalized (requires join)
// Comment
{
  _id: 1,
  user_id: 123,
  text: "Great post!"
}
// User
{
  _id: 123,
  name: "John"
}

// ✅ FAST: Denormalized (no join)
{
  _id: 1,
  user_id: 123,
  userName: "John",  // Duplicated!
  text: "Great post!"
}

// In high-read scenarios (1B comments read vs. 1K user updates):
// Denormalization saves massive performance overhead
```

---

## Q46. TTL (Time to Live): How do you automatically expire millions of session tokens without running a manual "clean-up" script?

### Answer
1. **TTL Index**: Create index with `expireAfterSeconds` property.
2. **Background Cleaner**: MongoDB automatically deletes expired documents.
3. **Redis Expiry**: Use `EXPIRE` key command in Redis for session tokens.

### MongoDB TTL Example
```javascript
// Create TTL index (auto-deletes after 1 hour)
db.sessions.createIndex(
  { createdAt: 1 },
  { expireAfterSeconds: 3600 }  -- 1 hour
);

// Insert session
db.sessions.insertOne({
  _id: ObjectId(),
  userId: 123,
  token: "abc123xyz",
  createdAt: new Date()
  // MongoDB automatically deletes this after 3600 seconds
});

// Check TTL status
db.sessions.getIndexes();
```

### Redis Equivalent
```bash
# Set session with 1-hour expiry
SET session:user123:token "abc123xyz" EX 3600

# Session automatically expires after 3600 seconds
GET session:user123:token  # Returns nil after expiry
```

---

## Q47. MapReduce for Analytics: You need to count the frequency of 1,000 different tags across 50 million posts. How do you use MapReduce?

### Answer
1. **Map Phase**: Emit each tag with count 1.
2. **Reduce Phase**: Sum counts for each tag.
3. **Alternative**: Use Aggregation Pipeline (faster in modern MongoDB).

### MongoDB MapReduce Example
```javascript
// Map function: emit each tag with count 1
var mapFunction = function() {
  this.tags.forEach(function(tag) {
    emit(tag, 1);
  });
};

// Reduce function: sum counts
var reduceFunction = function(key, values) {
  return Array.sum(values);
};

// Execute MapReduce
db.posts.mapReduce(mapFunction, reduceFunction, {
  out: "tag_counts"
});

// View results
db.tag_counts.find().sort({ value: -1 }).limit(10);
```

### Modern Alternative: Aggregation Pipeline (Faster)
```javascript
db.posts.aggregate([
  { $unwind: "$tags" },
  { $group: { _id: "$tags", count: { $sum: 1 } } },
  { $sort: { count: -1 } },
  { $limit: 10 }
]);
```

---

## Q48. Large Object Storage: A user tries to upload a 20MB JSON file to MongoDB (limit is 16MB). How do you handle this using GridFS?

### Answer
1. **GridFS**: Splits large files into 255KB chunks stored in separate collection.
2. **Metadata Storage**: Stores file metadata (filename, upload date, etc.) separately.
3. **Streaming Upload/Download**: Avoids loading entire file into memory.

### MongoDB GridFS Example
```javascript
// Initialize GridFS
const bucket = new GridFSBucket(db, { bucketName: 'uploads' });

// Streaming upload (20MB file)
const uploadStream = bucket.openUploadStream("large_file.json", {
  metadata: { 
    userId: 123,
    uploadDate: new Date(),
    contentType: "application/json"
  }
});

fs.createReadStream("./large_file.json")
  .pipe(uploadStream)
  .on('finish', function(result) {
    console.log(`Uploaded file ID: ${result._id}`);
  });

// Streaming download
cosnt downloadStream = bucket.openDownloadStream(fileId);
downloadStream.pipe(fs.createWriteStream("./downloaded_file.json"));
```

---

## Q49. Multi-Region Sync: How do you keep data in sync between a US and Asia data center with 200ms latency?

### Answer
1. **Async Replication**: Accept replication lag; use event sourcing to handle conflicts.
2. **Event Log**: Write all changes to an immutable event log.
3. **Conflict Resolution**: Use Last-Write-Wins or Vector Clocks.
4. **Read Preference**: Route reads to nearest region; accept eventual consistency.

### Architecture
```
Application (US) → Write to US DB + Event Log
                 → Async publish to Kafka
                 → Kafka propagates to Asia region
                 → Asia DB consumes and applies changes
```

### Implementation Example
```javascript
// Write to local database
await usDb.users.updateOne(
  { _id: 123 },
  { $set: { name: "John", _version: 2 } }
);

// Emit change event
EventBus.emit('user.updated', {
  userId: 123,
  name: "John",
  version: 2,
  timestamp: Date.now()
});

// Async propagation to Asia
kafka.produce('region-sync-topic', {
  userId: 123,
  name: "John",
  version: 2,
  timestamp: Date.now(),
  source: 'US'
});

// Asia region applies
asiaDb.users.updateOne(
  { _id: 123 },
  { $set: { name: "John", _version: 2 } },
  { upsert: true }  // Create if doesn't exist
);
```

---

## Q50. Data Locality: How do you ensure a user's data is always stored on the node closest to their physical location?

### Answer
1. **Geo-hashing**: Hash user location into shard key.
2. **Region-based Sharding**: Shard by country/region code.
3. **CDN for Read Cache**: Cache data geographically.
4. **Write to Local, Replicate Globally**: Write locally, async replicate to other regions.

### Cassandra Implementation
```java
// Shard by region
//Region (US, EU, ASIA) -> Multiple data centers within each region

// Keyspace replication strategy
CREATE KEYSPACE users
WITH replication = {
  'class': 'NetworkTopologyStrategy',
  'US': 3,      // 3 replicas in US
  'EU': 3,      // 3 replicas in EU
  'ASIA': 3     // 3 replicas in ASIA
};

// Routing logic in application
String userRegion = getUserRegion(userId);  // "US", "EU", "ASIA"
Cluster cluster = userRegionClusters.get(userRegion);
Session session = cluster.connect("users");

// Write to local, replicate globally
session.execute("INSERT INTO users (user_id, name, region) VALUES (" + 
  userId + ", '" + name + "', '" + userRegion + "')");
// Cassandra automatically replicates to other regions
```

---

## Q51. Semantic Recovery: After a crash, your restored data is "semantically" identical but "physically" different. How do you verify integrity?

### Answer
1. **Checksum Validation**: Compare checksums of actual data.
2. **Constraint Validation**: Run database constraints to detect corruption.
3. **Application-Level Validation**: Execute business logic checks.
4. **Data Comparison**: Sample rows and compare with backup.

### Implementation
```sql
-- Checksum validation
SELECT 
  CHECKSUM_AGG(CHECKSUM(*)) as data_checksum
FROM users;

-- Compare with known value after restore
-- If different, corruption detected

-- Constraint validation
SELECT COUNT(*) FROM users 
WHERE email IS NULL;  -- Should match expectations

-- Row count comparison
SELECT COUNT(*) FROM users;  -- Compare with backup count

-- Referential integrity check
SELECT COUNT(*) FROM orders o
LEFT JOIN users u ON o.user_id = u.id
WHERE u.id IS NULL;  -- Should be 0 (orphaned orders = corruption)
```

---

## Q52. Key Selection: Why is choosing a Timestamp as a shard key a bad idea for a high-traffic app?

### Answer
1. **Hotspot Problem**: All new writes go to current timestamp shard.
2. **Uneven Distribution**: Old timestamp data becomes cold while current is hot.
3. **Rebalancing Needed**: Constant need to move data as time progresses.

### Bad Example
```
Timestamp as shard key:
Shard 1: 2024-01-01 - 2024-01-10 (COLD - no writes)
Shard 2: 2024-04-28 (HOT - 100K writes/sec)
Shard 3: 2024-04-29 (EMPTY)

Result: One server overloaded, others idle
```

### Better Approach
```java
// Composite key: region + timestamp
shardKey = hash(region) + "-" + (timestamp / 3600);  
// Distributes evenly across regions AND time buckets

// Or use round-robin with timestamp
shardKey = (counter % NUM_SHARDS) + "-" + timestamp;
```

---

## Q53. ACID in NoSQL: You need transactional safety for a payment feature in a NoSQL database. How do you implement this?

### Answer
1. **Multi-Document Transactions**: MongoDB 4.0+ supports ACID transactions.
2. **Event Sourcing**: Store immutable events instead of state.
3. **Saga Pattern**: Distributed transaction across multiple services.
4. **Idempotency**: Make operations idempotent to handle retries safely.

### MongoDB Transactions Example
```javascript
// ACID transaction across multiple documents
const session = db.getMongo().startSession();
session.startTransaction();

try {
  // Debit from account A
  db.accounts.updateOne(
    { _id: "account_A" },
    { $inc: { balance: -100 } },
    { session: session }
  );
  
  // Credit to account B
  db.accounts.updateOne(
    { _id: "account_B" },
    { $inc: { balance: 100 } },
    { session: session }
  );
  
  // Record transaction
  db.transactions.insertOne(
    { 
      from: "account_A",
      to: "account_B",
      amount: 100,
      status: "completed",
      timestamp: new Date()
    },
    { session: session }
  );
  
  session.commitTransaction();
} catch (error) {
  session.abortTransaction();
  throw error;
} finally {
  session.endSession();
}
```

---

## Q54. Read Repair: How does a distributed database like Cassandra fix an inconsistent record when it's read by a user?

### Answer
1. **Read Repair**: Automatically detects version mismatch during read.
2. **Quorum Read**: Reads from multiple replicas and compares versions.
3. **Anti-Entropy**: Repairs older replicas with latest version.
4. **Timestamp Versioning**: Uses timestamp to determine "latest" version.

### Cassandra Read Repair Process
```
1. Client requests data from replica 1
2. Cassandra quorum reads: replica 1, replica 2, replica 3
3. Compares all three versions
   - Replica 1: v2 (timestamp: 100)
   - Replica 2: v1 (timestamp: 50)
   - Replica 3: v2 (timestamp: 100)
4. Detects mismatch (replica 2 is stale)
5. Automatically writes v2 (latest) to replica 2
6. Returns v2 to client

Result: Inconsistency fixed automatically during read
```

### Configuration
```sql
-- Enable read repair
ALTER TABLE users WITH read_repair_chance = 0.1;  -- 10% of reads trigger repair

-- Or use background repair
nodetool repair -pr  -- Repair by partition range
```

---

## Q55. Polyglot Persistence: You use SQL for payments and NoSQL for social feeds. How do you keep the "User ID" consistent across both?

### Answer
1. **Single Source of Truth**: Assign user ID in one system, replicate to others.
2. **UUID**: Use UUIDs (not auto-increment) for cross-system consistency.
3. **User Service**: Central service manages user IDs.
4. **Event Publishing**: Publish user creation events to sync across systems.

### Implementation Architecture
```
User Registration:
  1. SQL DB (Payments): Generate UUID, insert user
  2. Publish event: { userId, createdAt }
  3. NoSQL (Feeds): Consume event, create user profile
  4. Both systems use same UUID
```

### Code Example
```java
// User microservice generates UUID
@PostMapping("/users")
public User createUser(@RequestBody UserRequest req) {
  String userId = UUID.randomUUID().toString();
  
  // Write to SQL database (Payments)
  User user = new User(userId, req.name, req.email);
  sqlUserRepo.save(user);
  
  // Publish event
  eventBus.publish("user.created", new UserCreatedEvent(userId, req.name));
  
  // NoSQL service listens and creates profile
  // @KafkaListener(topics = "user.created")
  // public void onUserCreated(UserCreatedEvent event) {
  //   mongoUserRepo.save(new UserProfile(event.userId, event.name));
  // }
  
  return user;
}

// Both systems use same userId format
String userId = "550e8400-e29b-41d4-a716-446655440000";  // UUID
sqlDb.payments.insert(userId, amount);
noqlDb.feeds.insert(userId, post);
```

---

## Q56. Database Migration: You are moving 500GB of data from SQL to NoSQL with zero downtime. How do your cut-over strategy?

### Answer
1. **Dual-Write Phase**: Write to both SQL and NoSQL simultaneously.
2. **Backfill Phase**: Copy historical data from SQL to NoSQL.
3. **Validation Phase**: Compare checksums and row counts.
4. **Read Routing**: Switch reads to NoSQL.
5. **Write Routing**: Switch writes to NoSQL.
6. **Cleanup**: Keep SQL as backup, eventually retire.

### Timeline
```
Phase 1: Dual-write (both SQL + NoSQL) - 3 days
Phase 2: Backfill historical data 500GB - 1-2 hours (night)
Phase 3: Validation + testing - 2-4 hours
Phase 4: Switch reads to NoSQL - 30 mins (rollback-ready)
Phase 5: Switch writes to NoSQL - 30 mins (rollback-ready)
Phase 6: Monitor performance - 24 hours
Phase 7: Retire SQL database - 1 week later
```

### Implementation
```java
// Phase 1: Dual Write
@Transactional
public void saveUser(User user) {
  // Write to SQL
  sqlUserRepo.save(user);
  
  // Write to MongoDB in parallel
  CompletableFuture.runAsync(() -> {
    mongoUserRepo.save(user);
  });
}

// Phase 2: Backfill (batch migration)
@Scheduled(cron = "0 0 2 * * *")  // 2 AM nightly
public void backfillToMongo() {
  int batchSize = 10000;
  long offset = 0;
  
  while (true) {
    List<User> batch = sqlUserRepo.findAll(
      PageRequest.of((int)(offset / batchSize), batchSize)
    ).getContent();
    
    if (batch.isEmpty()) break;
    
    mongoUserRepo.saveAll(batch);
    offset += batch.size();
  }
}

// Phase 4: Switch reads
public User getUser(String userId) {
  try {
    return mongoUserRepo.findById(userId);  // Try NoSQL first
  } catch (Exception e) {
    return sqlUserRepo.findById(userId);  // Fallback to SQL
  }
}

// Phase 5: Switch writes
@Transactional
public void saveUser(User user) {
  mongoUserRepo.save(user);  // Primary
  // Async write to SQL for backup
}
```

---

## Q57. Search Engines (ELK): Your database is too slow for "fuzzy search." How do you sync data to Elasticsearch in real-time?

### Answer
1. **Debezium CDC**: Captures database changes in real-time.
2. **Kafka as Message Broker**: Routes changes to Elasticsearch.
3. **Kafka Connect**: Pre-built connectors for Elasticsearch.

### Architecture
```
SQL DB → Debezium CDC → Kafka → Kafka Connect → Elasticsearch
```

### Implementation
```yaml
# Debezium MySQL Connector
{
  "name": "mysql-debezium",
  "config": {
    "connector.class": "io.debezium.connector.mysql.MySqlConnector",
    "database.hostname": "mysql-host",
    "database.user": "root",
    "database.password": "password",
    "database.server.id": "1",
    "database.server.name": "mysql-server",
    "database.include.list": "ecommerce",
    "table.include.list": "ecommerce.products",
    "plugin.name": "pgoutput",
    "publication.name": "products_pub"
  }
}

# Kafka Connect Elasticsearch Sink
{
  "name": "elasticsearch-sink",
  "config": {
    "connector.class": "com.datamountaineer.streamreactor.connect.elasticsearch.ElasticsearchSinkConnector",
    "tasks.max": "1",
    "topics": "mysql-server.ecommerce.products",
    "connection.url": "http://elasticsearch:9200",
    "type_name": "_doc"
  }
}
```

### Real-Time Sync Flow
```java
// Change event from database
{
  "op": "u",  // update operation
  "before": { "id": 1, "name": "Old Name", "price": 100 },
  "after": { "id": 1, "name": "New Name", "price": 150 },
  "ts_ms": 1640000000000
}

// Elasticsearch index updated automatically
PUT /products/_doc/1
{
  "id": 1,
  "name": "New Name",
  "price": 150,
  "updated_at": "2021-12-20T12:00:00Z"
}
```

---

## Q58. Read Replicas: Your primary DB is at 100% CPU. How do you offload report generation queries to a read-only replica?

### Answer
1. **Create Read Replica**: Database-level read-only copy.
2. **Route Reports to Replica**: Separate reporting queries from transactional queries.
3. **Replication Lag**: Accept slightly stale data (typically <1 second for reports).
4. **Connection Pooling**: Use separate connection pools for read replicas.

### MySQL Implementation
```sql
-- Create read replica (on different server)
CHANGE MASTER TO
  MASTER_HOST = 'primary-db.example.com',
  MASTER_USER = 'repl_user',
  MASTER_PASSWORD = 'password',
  MASTER_LOG_FILE = 'mysql-bin.000001',
  MASTER_LOG_POS = 987654;

START SLAVE;

-- Verify replication status
SHOW SLAVE STATUS\G
-- Check: Seconds_Behind_Master (should be < 1)
```

### Application Routing
```java
@Repository
public class UserRepository {
  @Autowired
  private JdbcTemplate primaryDb;
  
  @Autowired
  private JdbcTemplate replicaDb;
  
  // Transactional queries to primary
  @Transactional
  public void saveUser(User user) {
    primaryDb.update("INSERT INTO users ...", user);
  }
  
  // Reports to replica
  public List<UserReport> generateReport() {
    return replicaDb.query(
      "SELECT state, COUNT(*) as count FROM users GROUP BY state",
      new RowMapper<UserReport>() { ... }
    );
  }
}
```

---

## Q59. Caching Strategy: You put Redis in front of your DB. How do you handle "Cache Invalidation" when a record changes?

### Answer
1. **Write-Through**: Update cache before database (risky).
2. **Write-Behind**: Update database, then cache asynchronously (fast, loses data on crash).
3. **Event-Driven Invalidation**: Publish event when data changes, invalidate cache subscribers.
4. **TTL + Lazy Load**: Expire cache after set time, reload on demand.

### Best Practice: Event-Driven Invalidation
```java
@Transactional
public void updateProduct(Product product) {
  productRepo.save(product);
  redis.delete("product:" + product.getId());  // Invalidate immediately
  eventPublisher.publish(new ProductUpdatedEvent(product.getId()));
}

@KafkaListener(topics = "product-updated")
public void onProductUpdated(Event event) {
  redis.delete("product:" + event.getProductId());  // Other services
}
```

---

## Q60. Audit Logging: You need to track every change to a table with 100 columns. Do you use triggers or an application-level event bus?

### Answer

| Approach | Pros | Cons |
|----------|------|------|
| **Database Triggers** | Captures ALL changes | Performance impact, hard to debug |
| **Application Event Bus** | Flexible, monitoring | Misses direct DB updates |
| **Hybrid** | Best of both | More complex |

### Recommendation: Hybrid Approach

```sql
-- Database trigger
CREATE TRIGGER users_audit_trigger
ON users
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
  INSERT INTO audit_log (
    table_name, operation, old_data, new_data, 
    user_id, timestamp
  )
  SELECT 
    'users', 
    CASE 
      WHEN EXISTS(SELECT 1 FROM inserted) AND EXISTS(SELECT 1 FROM deleted) THEN 'UPDATE'
      WHEN EXISTS(SELECT 1 FROM inserted) THEN 'INSERT'
      WHEN EXISTS(SELECT 1 FROM deleted) THEN 'DELETE'
    END,
    (SELECT * FROM deleted FOR JSON PATH) as old_data,
    (SELECT * FROM inserted FOR JSON PATH) as new_data,
    SESSION_USER,
    GETDATE();
END;
```

### Application-Level Audit (Complementary)
```java
@Transactional
@Service
public class UserService {
  @Autowired
  private AuditLogger auditLogger;
  
  public void updateUser(String userId, UserUpdateRequest req) {
    User oldUser = userRepository.findById(userId);
    User newUser = userRepository.update(userId, req);
    
    // Send to audit system (Elasticsearch)
    auditLogger.log(new AuditEvent(
      userId,
      "UPDATE",
      oldUser,
      newUser,
      getCurrentUser(),
      LocalDateTime.now()
    ));
  }
}
```

---

## Q61. Storage Costs: Storing 100 columns per row is expensive. How do you use data compression without killing CPU performance?

### Answer
1. **Column Compression**: Use native database compression.
2. **Partitioning**: Separate hot/cold data.
3. **Columnar Formats**: Use Parquet for analytical data.
4. **Encoding**: Use appropriate encoding (dictionary, RLE).

### PostgreSQL Compression
```sql
-- Column compression
CREATE TABLE users (
  id INT,
  name TEXT COMPRESSION pglz,  -- PostgreSQL 14+
  email TEXT COMPRESSION zstd,
  data JSONB COMPRESSION zstd
) WITH (compression = 'pglz');

-- Table-level compression
CREATE TABLE large_table (...)
WHERE access_method = 'heap'  -- Default
SET compression = 'pglz';

-- Check compression ratio
ANALYZE;
SELECT 
  schemaname,
  tablename,
  pg_size_pretty(pg_total_relation_size(schemaname||'.'||tablename)) as size,
  100 * pg_total_relation_size(schemaname||'.'||tablename) / 
    (SELECT sum(pg_total_relation_size(schemaname||'.'||tablename)) 
     FROM pg_tables WHERE tablename LIKE 'large_%') as pct
FROM pg_tables;
```

### Parquet Format for Analytics (Columnar)
```python
# Store analytical data in Parquet (40-80% compression)
import pandas as pd

df = pd.read_sql("SELECT * FROM users", conn)
df.to_parquet("users_analysis.parquet", compression='snappy')

# Query compressed columnar data directly in Spark
spark.read.parquet("users_analysis.parquet").filter(
  col("status") == "active"
).count()  # Only reads necessary columns
```

---

## Q62. Database Snapshotting: How do you take a backup of a 2TB database without locking the tables for hours?

### Answer
1. **Incremental Backups**: Back up only changes since last backup.
2. **Snapshots**: Use storage-level snapshots (near-instant).
3. **Streaming Backups**: Stream data without locking.
4. **Read Replicas**: Backup from read replica instead of primary.

### Best Approach: Storage Snapshots
```bash
# AWS RDS/EBS Snapshot (near-instant, no lock)
aws rds create-db-snapshot \
  --db-instance-identifier my-database \
  --db-snapshot-identifier my-database-snap-$(date +%Y%m%d)

# Takes ~5-10 seconds regardless of size
```

### MySQL Streaming Backup (Alternative)
```bash
# Using Percona MySQL with streaming
innobackupex --stream=xbstream \
  --parallel=4 \
  --user=backup \
  --password=??? \
  ./ | xbstream -x -C /backup/2024/

# Runs concurrently, no locking
```

### PostgreSQL pg_basebackup
```bash
# Stream backup without stopping the database
pg_basebackup -h localhost -D /backup/pg_backup \
  --wal-method=stream \
  --format=tar \
  --gzip

# Then apply WAL files for incremental backups
```

---

## Q63. Connection Pooling: Your app crashes when 5,000 users hit it at once because it runs out of DB connections. How do you fix this?

### Answer
1. **Connection Pool**: Limit and reuse connections.
2. **Pool Size**: Typically 10-20 connections per CPU core.
3. **Queue Timeouts**: Reject requests if pool exhausted (fail fast).
4. **Circuit Breaker**: Prevent cascading failures.

### HikariCP Configuration (Java)
```properties
# application.properties
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.leak-detection-threshold=60000
```

### Java Code
```java
@Configuration
public class DataSourceConfig {
  @Bean
  public DataSource dataSource() {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl("jdbc:mysql://localhost:3306/db");
    config.setUsername("root");
    config.setPassword("password");
    config.setMaximumPoolSize(20);  // Max 20 connections
    config.setMinimumIdle(5);       // Keep at least 5 open
    config.setConnectionTimeout(30000);  // Wait 30s max
    config.setIdleTimeout(600000);  // Close after 10 minutes idle
    
    return new HikariDataSource(config);
  }
}

// Application logic
@Service
public class UserService {
  @Autowired
  private DataSource dataSource;
  
  public List<User> getUsers() throws SQLException {
    try (Connection conn = dataSource.getConnection()) {
      // Use connection from pool
      // After done, connection returns to pool
      ...
    }
    // Connection automatically returned to pool
  }
}
```

---

## Q64. Hardware vs. Software: When is it cheaper to "Buy more RAM" (Vertical Scale) vs. "Rewrite the Query" (Optimization)?

### Answer

| Scenario | Recommendation |
|----------|-----------------|
| **Poorly indexed queries** | Optimize query first |
| **N+1 query problems** | Rewrite application logic |
| **Inefficient joins** | Optimize query |
| **Need single-digit latency** | Both (optimize + more RAM) |
| **Already optimized but still slow** | Scale vertically |
| **Running out of capacity but can't rewrite** | Scale horizontally |

### Cost Analysis Example
```
Scenario: Query takes 30 seconds

Option 1: Buy more RAM ($10K/month)
  - Upgrade from 64GB to 256GB
  - Query time: 5 seconds
  - Cost: $10K/month ongoing

Option 2: Optimize Query ($5K one-time)
  - Add missing index
  - Rewrite slow JOIN
  - Query time: 0.5 seconds
  - Cost: $5K one-time

DECISION: Optimize first, then scale if needed
```

### When to Scale Hardware
```java
// Scenario: Query is already optimal but still slow
// Reason: Simply too much data to process

// Add more RAM for larger buffer pool
SELECT sql_text, logical_reads
FROM sys.dm_exec_cached_plans
INNER JOIN sys.dm_exec_query_stats ON ...
ORDER BY logical_reads DESC;

// If buffer pool hit ratio < 99%, add RAM
DBCC MEMORYSTATUS;
```

---

## Q65. Real-World Challenge: Duplicate Customer Records Bug

### Scenario
A data import bug created 1 million duplicate customer records in a table with no primary key. The system was accepting duplicate entries and billing them multiple times.

### Challenge Faced
1. **No Primary Key**: Couldn't rely on ID for uniqueness
2. **Massive Scale**: 1M duplicates to clean up
3. **Production Data**: Can't stop the system
4. **Business Risk**: Wrong deletion = lost customer data

### Solution Implemented
```sql
-- Step 1: Add temporary primary key on all columns hash
ALTER TABLE customers 
ADD temp_id INT IDENTITY PRIMARY KEY;

-- Step 2: Identify duplicates using ROW_NUMBER
WITH duplicate_cte AS (
  SELECT 
    temp_id,
    ROW_NUMBER() OVER (PARTITION BY email, phone, name ORDER BY created_at DESC) as rn
  FROM customers
)
SELECT temp_id FROM duplicate_cte WHERE rn > 1;

-- Step 3: Delete in batches to avoid locking
DECLARE @batch_size INT = 10000;
DECLARE @min_id INT;

WHILE EXISTS (
  SELECT 1 FROM duplicate_cte WHERE rn > 1
)
BEGIN
  DELETE TOP(@batch_size) FROM customers
  WHERE temp_id IN (
    SELECT temp_id FROM duplicate_cte WHERE rn > 1
  );
  
  WAITFOR DELAY '00:00:05';  -- 5 second pause between batches
END;

-- Step 4: Add actual primary key
ALTER TABLE customers DROP CONSTRAINT PK_temp_id;
ALTER TABLE customers ALTER COLUMN email VARCHAR(100) NOT NULL;
ALTER TABLE customers ADD CONSTRAINT PK_customers PRIMARY KEY (email);
```

### Prevention Going Forward
```sql
-- Create unique constraint
CREATE UNIQUE INDEX UX_customer_unique 
ON customers(email, phone) 
WHERE deleted_at IS NULL;

-- Validate before insert via trigger
CREATE TRIGGER trg_prevent_duplicate_customer
BEFORE INSERT ON customers
FOR EACH ROW
BEGIN
  IF EXISTS (SELECT 1 FROM customers 
             WHERE email = NEW.email 
             AND phone = NEW.phone)
  THEN
    RAISE ERROR 'Duplicate customer';
  END IF;
END;
```

**Result**: Removed 1M duplicates, prevented future duplicates

---

## Q66. Real-World Challenge: Query Performance Degradation (1s → 30s)

### Scenario
A product search query that was running in 1 second suddenly took 30 seconds. Sales team reported orders weren't being processed.

### Root Cause Investigation

```sql
-- Step 1: Analyze execution plan
SET STATISTICS IO ON;
SET STATISTICS TIME ON;

SELECT * FROM products 
WHERE category_id = 123 
AND stock > 0 
AND created_at > DATEADD(DAY, -30, GETDATE());

-- Result showed: Table scan instead of index seek
-- SQL Server was choosing full scan over index
```

### Root Causes Identified
1. **Stale Statistics**: Statistics weren't updated in 3 months
2. **Index Fragmentation**: Index fragment level was 78% (highly fragmented)
3. **Parameter Sniffing**: Query plan cached for high-volume category wasn't optimal for low-volume category

### Solution Implemented
```sql
-- Solution 1: Update statistics
UPDATE STATISTICS products;
DBCC SHOW_STATISTICS (products, IX_products_category);

-- Solution 2: Rebuild fragmented index
ALTER INDEX IX_products_category ON products REBUILD;

-- Solution 3: Use OPTION(RECOMPILE) to avoid parameter sniffing
SELECT * FROM products 
WHERE category_id = @category_id 
AND stock > 0 
AND created_at > DATEADD(DAY, -30, GETDATE())
OPTION (RECOMPILE);

-- Solution 4: Add missing index hint
CREATE NONCLUSTERED INDEX IX_products_search
ON products(category_id, stock, created_at)
INCLUDE (name, price);
```

### Monitoring Prevention
```sql
-- Scheduled job to maintain indexes
-- Run daily
ALTER INDEX ALL ON products REORGANIZE;  -- < 10% fragmentation
ALTER INDEX ALL ON products REBUILD;    -- > 10% fragmentation

-- Scheduled job to update statistics
-- Run weekly
EXEC sp_updatestats;
```

**Result**: Query time reduced back to 0.8 seconds

---

## Q67. Real-World Challenge: Billion Records Search Optimization

### Scenario
An e-commerce platform needed to search for 3 keywords (e.g., "blue", "cotton", "shirt") across 100+ columns in 1 billion product records without full table scans.

### Initial Problem
```
Products Table: 1 Billion rows
Columns: 100+ (name, description, tags, category, brand, material, color, etc.)
Query: Find products with ALL 3 words
Naive approach: 
  SELECT * FROM products
  WHERE (name LIKE '%blue%' OR description LIKE '%blue%' ...)
  AND (name LIKE '%cotton%' OR description LIKE '%cotton%' ...)
  AND (name LIKE '%shirt%' OR description LIKE '%shirt%' ...)
  
Result: CATASTROPHIC FULL TABLE SCAN - 45 minutes
```

### Solution: Multi-Layer Approach

#### Layer 1: SQL Full-Text Search
```sql
-- Create full-text catalog
CREATE FULLTEXT CATALOG ft_products AS DEFAULT;

-- Create full-text index on key searchable columns
CREATE FULLTEXT INDEX ON products
(
  name LANGUAGE 'English',
  description LANGUAGE 'English',
  tags LANGUAGE 'English',
  materials LANGUAGE 'English'
)
KEY INDEX PK_products
WITH (CHANGE_TRACKING = AUTO);

-- Search query (milliseconds for 1B rows)
SELECT TOP 100 p.product_id, p.name, p.price, ft.RANK
FROM products p
INNER JOIN CONTAINSTABLE(products, 
  (name, description, tags, materials), 
  'blue AND cotton AND shirt') ft
ON p.product_id = ft.[KEY]
ORDER BY ft.RANK DESC;

-- Results: 2-3 seconds for 1B rows
```

#### Layer 2: Elasticsearch for Advanced Search
```json
// Index products in Elasticsearch
POST /products/_bulk
{ "index": { "_id": 1 } }
{ "name": "Blue Cotton Shirt", "description": "...", "tags": ["blue", "cotton", "shirt"] }

// Define analyzer for better search
PUT /products
{
  "settings": {
    "analysis": {
      "analyzer": {
        "product_analyzer": {
          "type": "custom",
          "tokenizer": "standard",
          "filter": ["lowercase", "stop"]
        }
      }
    },
    "mappings": {
      "properties": {
        "name": { "type": "text", "analyzer": "product_analyzer" },
        "description": { "type": "text", "analyzer": "product_analyzer" },
        "tags": { "type": "keyword" }
      }
    }
  }
}

// Search with all 3 words (100ms for 1B docs)
GET /products/_search
{
  "query": {
    "bool": {
      "must": [
        { "match": { "name": "blue" } },
        { "match": { "description": "cotton" } },
        { "match": { "tags": "shirt" } }
      ]
    }
  },
  "size": 100
}
```

#### Layer 3: Caching Layer
```java
@Service
public class ProductSearchService {
  @Autowired
  private RedisTemplate<String, List<Product>> redis;
  
  @Autowired
  private ProductRepository productRepo;
  
  public List<Product> search(String word1, String word2, String word3) {
    String cacheKey = "search:" + 
      word1 + ":" + word2 + ":" + word3;
    
    // Try cache (millions of cached searches)
    List<Product> cached = redis.opsForValue().get(cacheKey);
    if (cached != null) {
      return cached;  // 1ms from Redis
    }
    
    // Hit Elasticsearch
    List<Product> results = elasticsearchService.search(
      word1, word2, word3
    );
    
    // Cache for 24 hours
    redis.opsForValue().set(cacheKey, results, 
      Duration.ofHours(24));
    
    return results;
  }
}
```

#### Layer 4: Asynchronous Indexing
```java
// Kafka produces product changes
@KafkaListener(topics = "product-events")
public void onProductChange(ChangeEvent event) {
  if (event.getOperation().equals("UPDATE")) {
    esClient.index(new IndexRequest("products")
      .id(event.getProductId())
      .source(event.getAfterData()));
  }
}
```

### Performance Comparison

| Approach | Time | Advantages | Disadvantages |
|----------|------|-----------|----------------|
| **LIKE with OR** | 45-60 min | Simple SQL | Catastrophic |
| **Full-Text Search** | 2-3 seconds | SQL Native, Good enough | Limited flexibility |
| **Elasticsearch** | 100-500 ms | Fast, Flexible, Ranked | Complexity |
| **Elasticsearch + Cache** | 1-10 ms | Fastest | Infrastructure |

### Recommended Stack
```
✓ Use Elasticsearch + Caching + Full-Text Indexing (SQL fallback)
✓ Async Kafka for index updates
✓ Redis for popular searches
✓ SQL Full-Text as fallback if Elasticsearch down
```

**Result**: Average search time: 150ms for 1 billion products with billions of daily searches

---

## Q68. Real-World Challenge: Race Condition in Payment Processing

### Scenario
Two simultaneous requests debit the same account: both read $100 balance, both try to debit $50, account ends up with $50 instead of $0.

### Solution: Pessimistic Locking
```sql
BEGIN TRANSACTION;
  SELECT balance FROM accounts WHERE account_id = 123 WITH (UPDLOCK);
  UPDATE accounts SET balance = balance - 50 WHERE account_id = 123;
COMMIT;
```

### Alternative: Optimistic Locking with Version
```sql
UPDATE accounts 
SET balance = balance - 50, version = version + 1
WHERE account_id = 123 AND version = 1;
-- If no rows updated, retry with new version
```

---

## Q69. Real-World Challenge: N+1 Query Problem

### Scenario
Display 100 posts with authors: 1 query to fetch posts + 100 queries to fetch authors = 101 total queries (SLOW!)

### Solution: Use JOIN FETCH
```java
@Query("SELECT p FROM Post p LEFT JOIN FETCH p.author WHERE p.published = true")
List<Post> findPublishedPosts();
```

### Alternative: MongoDB Aggregation Pipeline
```javascript
db.posts.aggregate([
  { $lookup: { from: "users", localField: "user_id", foreignField: "_id", as: "author" } },
  { $unwind: "$author" }
]);
```

**Result**: 101 queries → 1 query with JOIN

---

## Q70. Real-World Challenge: Database Deadlock in Multi-Table Transaction

### Scenario
Transaction A locks Table1 then Table2. Transaction B locks Table2 then Table1. Both wait for each other → DEADLOCK.

### Solution: Lock in Consistent Order
```java
public void transfer(Long fromId, Long toId, BigDecimal amount) {
  // Always lock by ID order (smallest first)
  Long id1 = Math.min(fromId, toId);
  Long id2 = Math.max(fromId, toId);
  
  accountRepository.lockForUpdate(id1);
  accountRepository.lockForUpdate(id2);
  // Process transfer
}
```

### Alternative: Retry with Exponential Backoff
```java
int maxRetries = 3;
for (int attempt = 1; attempt <= maxRetries; attempt++) {
  try {
    transfer(fromId, toId, amount);
    return;
  } catch (DeadlockException e) {
    Thread.sleep((long) Math.pow(2, attempt) * 100);
  }
}
```

---

## Q71. Real-World Challenge: Stale Cache Causing Revenue Loss

### Scenario
Product price cached in Redis ($100). Admin updates to $150. Customers pay $100. Revenue shortfall detected in audit.

### Solution: Event-Driven Cache Invalidation
```java
@Transactional
public void updateProduct(Product product) {
  productRepo.save(product);
  redis.delete("product:" + product.getId());  // Invalidate immediately
  eventPublisher.publish(new ProductUpdatedEvent(product.getId()));
}

@KafkaListener(topics = "product-updated")
public void onProductUpdated(Event event) {
  redis.delete("product:" + event.getProductId());  // Other services
}
```

---

## Q72. Real-World Challenge: MongoDB Out of Memory from Large Query

### Scenario
Query loads all 10M activity documents into memory → OOM crash.

### Solution: Stream Results in Batches
```javascript
const batchSize = 5000;
const cursor = db.activities.find().batchSize(batchSize);

while (cursor.hasNext()) {
  const batch = [];
  for (let i = 0; i < batchSize && cursor.hasNext(); i++) {
    batch.push(cursor.next());
  }
  processBatch(batch);
  batch.clear();
}
```

### Alternative: Aggregation Pipeline
```javascript
db.activities.aggregate([
  { $match: { user_id: { $in: userIds } } },
  { $limit: 100000 },
  { $group: { _id: "$user_id", count: { $sum: 1 } } }
]);
```

---

## Q73. Real-World Challenge: Split-Brain in Multi-Region Setup

### Scenario
US and EU data centers partition. Both accept writes. Order #1001: US writes $100, EU writes $150. Conflict when partition heals.

### Solution: Last-Write-Wins with Timestamps
```sql
INSERT INTO orders (order_id, amount, timestamp) VALUES (1001, 100, 1640000000);

-- On sync, keep the one with highest timestamp
UPDATE orders SET amount = 150, timestamp = 1640000010
WHERE order_id = 1001 AND timestamp < 1640000010;
```

### Alternative: Quorum-Based Writes
```java
// 3 regions: require 2/3 succeed
int successes = 0;
if (usDb.write(order)) successes++;
if (euDb.write(order)) successes++;
if (apDb.write(order)) successes++;

if (successes < 2) throw new QuorumFailedException();
```

---

## Q74. Real-World Challenge: Slow Report on 500M Row Table

### Scenario
Daily report query on loyalty_points table with 500M rows takes 45 minutes, blocking other queries.

### Solution 1: Partitioning by Year
```sql
CREATE TABLE loyalty_2023 PARTITION OF loyalty_points
  FOR VALUES FROM ('2023-01-01') TO ('2024-01-01');

-- Query now only scans 2023 partition (not all 500M rows)
-- Result: 2 minutes (partition pruning)
```

### Solution 2: Materialized View
```sql
CREATE MATERIALIZED VIEW loyalty_summary AS
SELECT DATE(member_since), tier_level, COUNT(*) as count
FROM loyalty_points
GROUP BY DATE(member_since), tier_level;

REFRESH MATERIALIZED VIEW loyalty_summary;

-- Report query: SELECT * FROM loyalty_summary WHERE date > '2023-01-01'
-- Result: milliseconds
```

---

## Q75. Real-World Challenge: Time Zone Issues in Global App

### Scenario
User in Singapore (UTC+8) creates order at 11:59 PM local time. Server stores as UTC (15:59 same day). Report queries for "orders on 2024-04-28" misses the order.

### Solution: Store Timezone with Timestamp
```sql
CREATE TABLE orders (
  order_id BIGINT,
  created_at_utc TIMESTAMP,
  user_timezone VARCHAR(50),  -- "Asia/Singapore"
  created_at_local TIMESTAMP
);

-- Report by LOCAL time (not UTC)
SELECT DATE(created_at_local) as order_date, COUNT(*)
FROM orders
WHERE user_timezone = 'Asia/Singapore'
GROUP BY DATE(created_at_local);
```

---

## Q76. Real-World Challenge: Hot Row Problem (100K Writes/sec to Same Row)

### Scenario
Global reconciliation row receives 100K updates per minute. Lock contention causes 5-second delays. Timeouts increase.

### Solution 1: Shard the Hot Row
```java
private static final int NUM_SHARDS = 100;

public void updateGlobalFund(BigDecimal amount) {
  int shard = ThreadLocalRandom.current().nextInt(NUM_SHARDS);
  updateRow("global_fund_shard_" + shard, amount);
}

public BigDecimal getTotalBalance() {
  BigDecimal total = BigDecimal.ZERO;
  for (int i = 0; i < NUM_SHARDS; i++) {
    total = total.add(getRow("global_fund_shard_" + i));
  }
  return total;  // Sum all shards
}
```

### Solution 2: Event Log + Cache
```sql
-- Append-only log (no contention!)
INSERT INTO fund_log (amount, type) VALUES (1000, 'CREDIT');

-- Cache the total (refresh every minute)
SELECT SUM(CASE WHEN type='CREDIT' THEN amount ELSE -amount END)
FROM fund_log;
```

---

## Q77. Real-World Challenge: Cascading Failures (Service B Timeout)

### Scenario
Service A calls Service B for each user (100 users × 30s timeout = 50 minutes). Service B crashes, exhausts connection pool, Service A crashes.

### Solution: Circuit Breaker + Timeout + Fallback
```java
@Service
public class ServiceBClient {
  
  @CircuitBreaker(failureThreshold = 5, delay = 60000)
  @Timeout(30000)
  public UserProfile getProfile(String userId) {
    return restTemplate.getForObject(...);
  }
}

// Usage with fallback
try {
  return serviceBClient.getProfile(userId);
} catch (CircuitBreakerOpenException e) {
  return getCachedProfile(userId);  // Fallback
}
```

### Alternative: Async Queue
```java
// Queue request instead of blocking
kafkaTemplate.send("profile-requests", new Request(userId));

// Service B processes at its own pace
// Service A returns immediately (doesn't block!)
```

---

## Q78. Real-World Challenge: Bulk Update Lock Escalation

### Scenario
ETL loop updates 100K customer rows one-at-a-time: 100K row locks → Lock escalation to TABLE lock → All queries blocked!

### Solution: Single Bulk Update
```sql
-- ❌ BAD: Loop in application
for (i = 1 to 100000) {
  UPDATE customers SET status='ACTIVE' WHERE id = i;
}

-- ✅ GOOD: Single statement
UPDATE customers 
SET status = 'ACTIVE'
WHERE id IN (SELECT id FROM source_list WHERE flag='TO_PROCESS');

-- Or batch with delay
UPDATE customers SET status='ACTIVE' WHERE id BETWEEN 1 AND 1000;
WAITFOR DELAY '00:00:01';  -- Allow other queries
UPDATE customers SET status='ACTIVE' WHERE id BETWEEN 1001 AND 2000;
```

---

## Q79. Real-World Challenge: Elasticsearch Index Out of Sync with Database

### Scenario
Product price indexed in Elasticsearch ($100). Database updated to $150 via direct SQL update. Elasticsearch still shows $100. Search results mislead customers.

### Solution: Change Data Capture (CDC) with Kafka
```
Database → Debezium CDC → Kafka → Elasticsearch
```

### Implementation
```java
@KafkaListener(topics = "product-changes")
public void onProductChanged(ChangeEvent event) {
  if (event.getOperation().equals("UPDATE")) {
    esClient.index(new IndexRequest("products")
      .id(event.getProductId())
      .source(event.getAfterData()));
  }
}
```

### Alternative: Dual Write
```java
@Transactional
public void updateProduct(Product product) {
  productRepository.save(product);  // SQL
  elasticsearchRepository.save(product);  // ES
}
```

---

## Q80. Real-World Challenge: Inefficient Index on Low-Selectivity Column

### Scenario
Index on Status column (only 3 values: ACTIVE, INACTIVE, PENDING) with 10M rows. Optimizer ignores index, does full table scan (30 seconds).

### Solution: Composite Index
```sql
-- ❌ BAD: Single-column index (low selectivity)
CREATE INDEX IX_status ON customers(status);

-- ✅ GOOD: Composite index
CREATE INDEX IX_status_created ON customers(status, created_at DESC)
INCLUDE (email, phone);  -- Covering index

-- ✅ BETTER: Selective index
CREATE INDEX IX_active_recent ON customers(created_at)
WHERE status = 'ACTIVE';  -- Only index active customers
```

---

## Q81. Real-World Challenge: Incorrect Query Result from Missing Index Statistics

### Scenario
Query suddenly takes 30 seconds (was 1 second). Table size doubled. Statistics not updated. Optimizer makes bad join plan.

### Solution: Update Statistics + Rebuild Index
```sql
-- Update statistics
UPDATE STATISTICS customers;
DBCC SHOW_STATISTICS (customers, IX_customers_id);

-- Rebuild fragmented index (>10% fragmentation)
ALTER INDEX IX_customers_id ON customers REBUILD;

-- Or reorganize (<10% fragmentation)
ALTER INDEX IX_customers_id ON customers REORGANIZE;

-- Scheduled maintenance (weekly)
EXEC sp_updatestats;
ALTER INDEX ALL ON customers REORGANIZE;
```


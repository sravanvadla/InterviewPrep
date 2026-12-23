# Batch Sync Logic: Database → Elasticsearch

## Problem Statement
**Scenario:** Sync 1M+ product records from PostgreSQL to Elasticsearch for real-time search
- Need to keep both systems in sync
- Minimize database load
- Ensure data consistency
- Handle failures gracefully

---

## Key Factors to Consider

### 1. **Change Detection Strategy** (How to know what changed)

#### Option A: Timestamp-Based (Most Common)

```sql
-- Add tracking columns to source table
ALTER TABLE products ADD COLUMN (
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    synced_at TIMESTAMP  -- Track when last synced to ES
);

-- Track changes: Pull records modified AFTER last sync
SELECT * FROM products
WHERE updated_at > (SELECT MAX(synced_at) FROM sync_log)
ORDER BY updated_at ASC;
```

**Advantages:**
- ✅ Simple to implement
- ✅ Works with any database
- ✅ Can resume from last checkpoint

**Disadvantages:**
- ❌ Clock skew issues (if server clocks drift)
- ❌ Timezone handling complex
- ❌ Database clock must be reliable

#### Option B: Sequence/Version Number

```sql
-- Add sequence column
ALTER TABLE products ADD COLUMN version BIGINT;

-- Track changes by version
SELECT * FROM products
WHERE version > (SELECT MAX(synced_version) FROM sync_log)
ORDER BY version ASC;
```

**Advantages:**
- ✅ No clock dependency
- ✅ Guaranteed order
- ✅ Better for distributed systems

#### Option C: Change Data Capture (CDC) [Advanced]

```
PostgreSQL:
- WAL (Write-Ahead Log) / Logical Replication
- Tool: Debezium
- Real-time streaming to Kafka/Elasticsearch

MySQL:
- Binlog replication
- Tool: Debezium / Maxwell
- Stream changes to Kafka

Architecture:
App → PostgreSQL Binlog → Debezium → Kafka → ES Consumer → Elasticsearch
       (all changes)        (CDC)    (queue)       (batch)
```

**Advantages:**
- ✅ True real-time (milliseconds)
- ✅ No missed changes
- ✅ Captures all operations (INSERT, UPDATE, DELETE)

**Disadvantages:**
- ❌ Complex infrastructure
- ❌ Requires Kafka/similar
- ❌ Operational overhead

---

### 2. **Batch Size** (How many records per sync)

#### Considerations:

**Too Small (100 records/batch):**
```
Pros:
✅ Low memory usage
✅ Fast commits

Cons:
❌ Too many database calls (1M records = 10,000 batches)
❌ Slow overall (network overhead)
❌ High CPU usage
```

**Optimal (5,000-10,000 records/batch):**
```
-- Balanced approach
SELECT * FROM products
WHERE updated_at > last_sync_time
ORDER BY updated_at ASC
LIMIT 10000;

Time: 50-100ms per batch
Total for 1M records: 100-200 batches × 50ms = 5-10 seconds
```

**Too Large (1M records/batch):**
```
Pros:
✅ Fewer database calls

Cons:
❌ High memory usage (1GB+)
❌ Network timeout risk
❌ Slow processing
❌ Single failure loses entire batch
```

**Recommendation:**
```
Batch Size = MIN(
    10000,                           # Max 10K records
    <Available Memory> / 1,000,       # Avoid OOM
    <Network Timeout> / <MS per row>  # Ensure completes in time
)
```

---

### 3. **Sync Frequency** (How often to sync)

| Strategy | Frequency | Use Case | Latency |
|----------|-----------|----------|---------|
| **Batch Sync** | Every 5-60 min | Bulk data, reports | 5-60 min delay ✅ |
| **Micro-batch** | Every 10-30 sec | Search index | 10-30 sec delay ✅ |
| **Real-time (CDC)** | Continuous | Inventory, stock | < 1 sec delay ✅✅ |

**For your search use case:**
```
Option 1: Batch every 5 minutes (acceptable for most users)
Option 2: CDC with Kafka (real-time, complex setup)
Option 3: Hybrid: Batch + CDC fallback
```

---

### 4. **State Management** (Track sync progress)

#### Sync Log Table:

```sql
CREATE TABLE sync_log (
    id INT PRIMARY KEY AUTO_INCREMENT,
    table_name VARCHAR(100),           -- 'products'
    last_synced_timestamp TIMESTAMP,   -- Last successful sync time
    last_synced_id BIGINT,             -- Last record ID processed
    total_records_synced INT,          -- How many in this batch
    status VARCHAR(20),                -- 'PENDING', 'IN_PROGRESS', 'FAILED', 'SUCCESS'
    error_message TEXT,                -- If failed, why
    started_at TIMESTAMP,
    completed_at TIMESTAMP
);

-- Example: Track last successful sync
SELECT * FROM sync_log 
WHERE table_name = 'products' AND status = 'SUCCESS'
ORDER BY completed_at DESC LIMIT 1;
```

#### Resume After Failure:

```sql
-- If sync failed at batch 500,000 records
-- Next sync starts from:
DECLARE @last_id = (
    SELECT last_synced_id FROM sync_log 
    WHERE table_name = 'products' AND status = 'SUCCESS'
);

SELECT * FROM products
WHERE id > @last_id
ORDER BY id ASC
LIMIT 10000;
```

---

### 5. **Handling Deletes** (How to sync deletions)

#### Problem: Source database records deleted, ES still has them

#### Solution A: Soft Delete (Recommended)

```sql
-- Add deleted flag
ALTER TABLE products ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE;

-- "Delete" = Mark as deleted
UPDATE products SET is_deleted = TRUE WHERE id = 123;

-- Sync includes deleted records
SELECT * FROM products
WHERE updated_at > last_sync_time
ORDER BY updated_at ASC;

-- In ES consumer:
if (record.is_deleted) {
    elasticsearchClient.delete(index, id);  // Remove from ES
} else {
    elasticsearchClient.index(record);      // Add/update
}
```

**Advantages:**
- ✅ Can recover deleted records
- ✅ Audit trail preserved
- ✅ Easy to sync

#### Solution B: Hard Delete with Deletion Log

```sql
-- Separate table tracks deleted IDs
CREATE TABLE deleted_records (
    id INT,
    table_name VARCHAR(100),
    deleted_at TIMESTAMP
);

-- When deleting:
INSERT INTO deleted_records VALUES (123, 'products', NOW());
DELETE FROM products WHERE id = 123;

-- Sync process:
1. Pull deleted records from deleted_records table
2. For each deleted ID: elasticsearchClient.delete(id)
3. Archive deleted_records (older than 30 days)
```

---

### 6. **Batch Sync Algorithm** (Step-by-step process)

```python
def batch_sync_products_to_elasticsearch():
    """
    Core batch sync logic
    """
    batch_size = 10000
    max_retries = 3
    
    try:
        # Step 1: Get last sync checkpoint
        last_sync = get_last_successful_sync('products')
        print(f"Last sync: {last_sync.completed_at}")
        
        # Step 2: Mark sync as IN_PROGRESS
        sync_id = log_sync_start('products', 'IN_PROGRESS')
        
        # Step 3: Fetch changed records in batches
        offset = 0
        total_synced = 0
        
        while True:
            # Get batch of changed records
            records = fetch_records(
                table='products',
                where=f"updated_at > '{last_sync.completed_at}'",
                limit=batch_size,
                offset=offset
            )
            
            if not records:
                break  # No more records
            
            # Step 4: Transform for Elasticsearch
            es_docs = []
            for record in records:
                doc = {
                    'id': record['id'],
                    'name': record['name'],
                    'description': record['description'],
                    'category': record['category'],
                    # ... all 100+ fields
                    'synced_at': datetime.now()
                }
                if record['is_deleted']:
                    doc['_delete'] = True  # Mark for deletion
                es_docs.append(doc)
            
            # Step 5: Bulk insert to Elasticsearch
            for attempt in range(max_retries):
                try:
                    es_client.bulk_index(
                        index='products',
                        docs=es_docs,
                        timeout='30s'
                    )
                    total_synced += len(records)
                    print(f"Synced {total_synced} records")
                    break
                    
                except Exception as e:
                    if attempt < max_retries - 1:
                        print(f"Batch failed, retrying... {e}")
                        sleep(5 ** attempt)  # Exponential backoff
                    else:
                        raise
            
            # Step 6: Move to next batch
            offset += batch_size
        
        # Step 7: Mark sync as SUCCESS
        log_sync_complete('products', 'SUCCESS', total_synced)
        
    except Exception as e:
        # Step 8: Mark sync as FAILED
        log_sync_complete('products', 'FAILED', error=str(e))
        send_alert(f"Products sync failed: {e}")
        raise
```

---

### 7. **Error Handling & Retry Logic**

#### Exponential Backoff:

```python
def sync_with_retry(batch_data, max_retries=3):
    for attempt in range(max_retries):
        try:
            elasticsearch.bulk_index(batch_data)
            return True
        except Exception as e:
            if attempt < max_retries - 1:
                wait_time = (2 ** attempt) + random(0, 1)  # 1s, 2s, 4s + jitter
                print(f"Retry in {wait_time}s after: {e}")
                sleep(wait_time)
            else:
                # All retries exhausted
                send_alert(f"Sync failed after {max_retries} attempts")
                return False
```

#### Circuit Breaker Pattern:

```python
class SyncCircuitBreaker:
    def __init__(self):
        self.failure_count = 0
        self.failure_threshold = 5
        self.state = 'CLOSED'  # Normal operation
    
    def record_failure(self):
        self.failure_count += 1
        if self.failure_count >= self.failure_threshold:
            self.state = 'OPEN'  # Stop sync attempts
            send_alert("Circuit breaker OPEN - ES down?")
    
    def is_available(self):
        return self.state == 'CLOSED'
    
    def reset(self):
        self.failure_count = 0
        self.state = 'CLOSED'
```

---

### 8. **Performance Optimization Factors**

#### Network:
```
- Batch size: 10,000 records (balance speed vs memory)
- Compression: gzip reduce network 50-70%
- Connection pooling: Reuse DB connections
```

#### Database:
```sql
-- Create index for efficient syncing
CREATE INDEX idx_products_updated_at 
ON products(updated_at) 
WHERE is_deleted = FALSE;

-- Query stats
EXPLAIN ANALYZE
SELECT * FROM products
WHERE updated_at > '2024-01-01'
ORDER BY updated_at ASC
LIMIT 10000;
-- Should use index, < 100ms
```

#### Elasticsearch:
```json
{
  "settings": {
    "number_of_replicas": 1,
    "refresh_interval": "30s",  // Don't refresh too often
    "index.codec": "best_compression"
  },
  "mappings": {
    "properties": {
      "name": { "type": "text", "analyzer": "standard" },
      "synced_at": { "type": "date" }
    }
  }
}
```

---

### 9. **Sync Architecture Decision Matrix**

| Scenario | Solution | Tools |
|----------|----------|-------|
| **1M products, 5-min latency OK** | Batch sync every 5 min | PostgreSQL → Python script → ES |
| **10M products, real-time needed** | CDC + Kafka streaming | Debezium → Kafka → Java consumer → ES |
| **100M products, complex logic** | Hybrid: Batch + CDC | Batch for bulk, CDC for real-time |
| **Geo-distributed (multiple DBs)** | CDC + Message Queue | MySQL Binlog → Kafka → Multi ES clusters |

---

## Complete Example: Batch Sync Architecture

```
┌─────────────────────────────────────────────────────┐
│ PostgreSQL (Source of Truth)                        │
│ ├─ products table (1M rows)                         │
│ ├─ updated_at (timestamp)                           │
│ └─ is_deleted (soft delete flag)                    │
└─────────────┬───────────────────────────────────────┘
              │
              │ (Every 5 minutes)
              ↓
┌─────────────────────────────────────────────────────┐
│ Batch Sync Service (Python/Java)                   │
│ ├─ 1. Check sync_log for last successful sync      │
│ ├─ 2. Query changed records (WHERE updated_at > X) │
│ ├─ 3. Fetch in batches of 10,000                   │
│ ├─ 4. Transform into ES documents                  │
│ ├─ 5. Bulk index to Elasticsearch                  │
│ ├─ 6. Update sync_log (progress + status)          │
│ └─ 7. Retry on failure (exponential backoff)       │
└─────────────┬───────────────────────────────────────┘
              │
              │ (Bulk insert 10K docs)
              ↓
┌─────────────────────────────────────────────────────┐
│ Elasticsearch (Search Index)                        │
│ ├─ products index                                   │
│ ├─ All 100+ fields indexed                          │
│ └─ multi_match query for 3-word search              │
└─────────────────────────────────────────────────────┘
              │
              ↑
              │ (Real-time search)
              │
        User Search API
```

---

## Key Takeaways (SSE Interview)

```
"For batch sync from database to Elasticsearch, I consider:

1. CHANGE DETECTION:
   - Timestamp-based (updated_at column) for simplicity
   - CDC (Debezium) for real-time if needed

2. BATCH SIZE:
   - 10,000 records per batch (balance speed vs memory)
   - Adjustable based on available resources

3. FREQUENCY:
   - Every 5 minutes for search use cases
   - Continuous for CDC if latency critical

4. STATE MANAGEMENT:
   - sync_log table tracks progress
   - Resume from last checkpoint on failure

5. DELETION HANDLING:
   - Soft delete flag (is_deleted)
   - Consumer checks flag and deletes from ES

6. ERROR HANDLING:
   - Exponential backoff (1s, 2s, 4s, ...)
   - Circuit breaker to prevent cascade failures

7. OPTIMIZATION:
   - Index on updated_at for fast query
   - Compression for network efficiency
   - Connection pooling for database

This approach handles 1M+ records reliably with 5-min latency."
```


# Kafka Interview Scenarios
source for kakfa
https://www.youtube.com/watch?v=5phy_mbrOBw

## Evolution: From REST APIs to Kafka

### Traditional Approach (REST API - Synchronous Communication)
- **Architecture**: Direct REST API calls from client to server
- **Characteristics**: Synchronous, blocking, tight coupling
- **Limitation**: If service is down, client hangs; no decoupling, no data durability

### Traditional Message Brokers (Asynchronous - RabbitMQ, ActiveMQ)
- **Purpose**: Decouple producer and consumer
- **Design focus**: Small messages, short-lived, one-to-one or one-to-few communication
- **Model**: Push-based (broker pushes messages to consumer)
- **Limitations**:
  - **Tight Coupling**: Consumer group design is rigid; changes require coordination
  - **Message Loss Risk**: Messages deleted immediately after consumption; no replay capability
  - **Limited Scalability**: Not designed for high-volume streaming; latency increases with throughput
  - **Not for Streaming**: Designed for task distribution, not continuous event streams
  - **Limited History**: No audit trail; events disappear once processed

### Why Kafka? (Distributed Event Streaming)
Kafka solves the above limitations:
- ✅ **High Throughput**: Millions of events/second without performance degradation
- ✅ **Event Replay**: Messages persist on disk for configurable duration (days/weeks/months)
- ✅ **Fault Tolerance**: Distributed cluster replicates data; broker failures don't lose data
- ✅ **Horizontal Scalability**: Partitions and clusters scale independently
- ✅ **Loose Coupling**: Multiple independent consumer groups read same topic simultaneously
- ✅ **Immutable Event Log**: Complete audit trail; enables event sourcing and bug recovery

---

## Kafka Fundamentals

### What is Kafka? (Key Concept: Commit Log, Not a Queue)
**Kafka is NOT just a message queue—it's a distributed commit log for events.**

- **Commit Log**: An append-only, immutable log of records (events) stored on disk
- **Immutable Events**: Once written, messages cannot be changed or deleted (until retention expires)
- **Time-Based Retention**: Events stored for configurable duration (default: 7 days); old events auto-deleted
- **Replay Capability**: Any consumer can re-read from any point in the log's history
- **Bug Recovery**: If a bug is discovered, replay old events with fixed logic to regenerate correct state

### Kafka Cluster Architecture
**Kafka runs as a distributed cluster (multiple servers working together)**

- **Broker**: A single Kafka server instance that stores data on disk
- **Cluster**: Logical group of multiple brokers working together for fault tolerance and scalability
- **Distributed System**: Data replicated across brokers; if one fails, others still serve requests
- **Fault Tolerance**: Minimum 3 brokers recommended; replication factor 3 means 3 copies of each partition

### Kafka Topics and Partitions

**Topic: Immutable Stream**
- A topic is an immutable stream of events (append-only log)
- All events in a topic are permanent (until retention expires)
- Multiple independent producer and consumer groups can read/write the same topic

**Partitions: Parallel Read/Write**
- Each topic is divided into **partitions** (sub-logs)
- Enables **parallel processing**: multiple consumers read different partitions simultaneously
- Enables **horizontal scalability**: add partitions to increase throughput

**Example**:
```
Topic: "order-events"
├─ Partition 0: [Event-1, Event-4, Event-7, ...]
├─ Partition 1: [Event-2, Event-5, Event-8, ...]
└─ Partition 2: [Event-3, Event-6, Event-9, ...]

Multiple consumers can read Partition 0, 1, 2 in parallel
```

### Ordering Guarantee (Per-Partition Only)
- **Ordering GUARANTEED**: Events within a single partition maintain order (FIFO)
- **Ordering NOT GUARANTEED**: Events across partitions may be interleaved
- **How to preserve entity order**: Send events with the same key (e.g., `userId` or `orderId`) → Kafka routes to same partition → order preserved
- **Cross-partition ordering**: Not possible; requires application-level coordination

### Pull-Based Model (Consumer Controls Pace)
**Kafka consumers PULL data from brokers (not pushed)**

- **Consumer Initiative**: Consumer requests data → Broker sends data (consumer-driven pace)
- **Backpressure Friendly**: Consumer can slow down without overwhelming broker
- **Opposite of traditional brokers**: Traditional brokers PUSH to consumers (broker-driven; risk of overwhelming slow consumers)

**Advantages of Pull Model**:
- Consumer controls processing rate
- No "push storms" overwhelming consumers
- Consumer can batch and optimize requests
- Enables easy scaling: add consumers without broker overhead

---

## Kafka APIs and Components - Different Ways to Interact with Kafka

### 1. Producer API - Write Events to Kafka

**Purpose**: Applications write events/messages to Kafka topics

**Key Characteristics**:
- Send messages to topics
- Specify partition via key (optional)
- Supports async and sync send
- Handles compression, batching, retries

**Example Use Cases**:
- Web application → writes user action events to Kafka
- Microservice → publishes order events
- IoT devices → stream sensor data

```java
KafkaProducer<String, String> producer = new KafkaProducer<>(props);
ProducerRecord<String, String> record = 
    new ProducerRecord<>("payment-events", "key123", "{...json...}");
producer.send(record, callback);
```

---

### 2. Consumer API - Read Events from Kafka

**Purpose**: Applications read and process events from Kafka topics

**Key Characteristics**:
- Pull-based consumption (consumer requests data)
- Consumer groups for parallel processing
- Offset management for replay and recovery
- Manual or auto commit offset

**Example Use Cases**:
- Analytics service → reads order events to generate reports
- Fraud detection → reads transactions in real-time
- Notification service → reads user events and sends emails

```java
KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
consumer.subscribe(Arrays.asList("payment-events"));
ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
for (ConsumerRecord<String, String> record : records) {
    // Process event
}
consumer.commitSync();
```

---

### 3. Admin API - Manage Kafka Infrastructure

**Purpose**: Programmatically manage Kafka cluster resources

**Capabilities**:
- Create/delete topics
- Manage consumer groups
- Monitor broker health
- Adjust partition counts
- Manage ACLs and security
- View cluster metadata

**Example Use Cases**:
- Automation: auto-create topics when new microservices deploy
- Monitoring: track consumer lag, ISR health
- Operations: scale topics based on metrics

```java
AdminClient admin = AdminClient.create(props);
CreateTopicsResult result = admin.createTopics(
    Arrays.asList(new NewTopic("payment-events", 3, (short) 3))
);
```

---

### 4. Kafka Streams API - Real-Time Stream Processing

**Purpose**: Process, aggregate, and transform Kafka data in real-time without external frameworks

**Key Capabilities**:
- **Stateless**: map, filter, flatMap transformations
- **Stateful**: aggregate, reduce, join operations
- **Windowing**: tumbling, hopping, session windows for time-based aggregations
- **Interactive Queries**: query application state
- **Fault Tolerance**: exactly-once semantics, changelog topics

**Real-World Examples Using Kafka Streams**:

1. **Fraud Detection**
   - Aggregate transaction amounts per user in real-time
   - Detect anomalies: if user spends > $10K in 5 minutes across different locations → flag as suspicious
   - Send to fraud-alerts topic for immediate action

2. **Session Aggregation**
   - Aggregate user clicks/actions within a 30-minute session window
   - Calculate user behavior metrics (bounce rate, engagement score)
   - Update user profile in real-time

3. **IoT Sensor Aggregation**
   - Read temperature sensors from 1000 devices
   - Aggregate average temperature per location every 10 seconds
   - Alert if average exceeds threshold

```java
StreamsBuilder builder = new StreamsBuilder();
KStream<String, Transaction> transactions = 
    builder.stream("transaction-events");

// Fraud detection: aggregate spending per user in 5-min window
transactions
    .selectKey((k, v) -> v.getUserId())
    .groupByKey()
    .windowedBy(TimeWindows.of(Duration.ofMinutes(5)))
    .aggregate(
        () -> 0.0,
        (userId, txn, total) -> total + txn.getAmount()
    )
    .toStream()
    .filter((windowed, total) -> total > 10000)
    .to("fraud-alerts");

Topology topology = builder.build();
```

**When to Use Kafka Streams**:
- ✅ Real-time processing with low latency
- ✅ Stateful computations (aggregations, joins)
- ✅ Stream processing without external dependencies
- ✅ Exactly-once semantics required

**When to Use Alternatives** (Spark, Flink):
- ❌ Complex machine learning models
- ❌ Batch processing with historical data
- ❌ Multi-cluster distributed processing

---

### 5. Kafka Connect API - Move Data Between Systems

**Purpose**: Reliably move data between Kafka and external systems (databases, cloud storage, data warehouses)

**Key Concepts**:

**Source Connectors** - External System → Kafka
- Continuously read from source system
- Write to Kafka topics
- Examples: DatabaseSourceConnector (PostgreSQL, MySQL), S3SourceConnector, MongoSourceConnector

**Sink Connectors** - Kafka → External System
- Read from Kafka topics
- Write to target system
- Examples: DatabaseSinkConnector (PostgreSQL, MySQL), ElasticsearchSinkConnector, S3SinkConnector, SnowflakeSinkConnector

**Benefits of Kafka Connect**:
- ✅ **Reusable Connectors**: Pre-built, open-source connectors (no custom coding)
- ✅ **Scalable**: Distribute connector tasks across multiple workers
- ✅ **Reliable**: Built-in retry logic, dead letter queues, exactly-once semantics
- ✅ **Configuration-Driven**: No coding required; JSON configuration files
- ✅ **Monitoring**: Built-in metrics and health checks

**Use Cases**:

| Scenario | Connector | Example |
|----------|-----------|---------|
| Real-time data lake | PostgreSQL → Kafka → S3/HDFS | Capture all database changes → write to data warehouse |
| Elasticsearch indexing | Kafka → Elasticsearch | All order events → searchable index |
| Cloud sync | Database → Kafka → Snowflake | Sync database changes to cloud data warehouse |
| Event archival | Kafka → S3 | Archive important events to cloud storage |
| Multi-database sync | DB1 → Kafka → DB2 | Replicate data across databases |

**Example - PostgreSQL to Kafka (Source Connector)**:
```json
{
  "name": "postgres-source",
  "config": {
    "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
    "database.hostname": "localhost",
    "database.port": "5432",
    "database.user": "postgres",
    "database.password": "password",
    "database.dbname": "mydb",
    "database.server.name": "postgres-server",
    "table.include.list": "public.users,public.orders",
    "plugin.name": "pgoutput",
    "publication.name": "dbz_publication"
  }
}
```
**Result**: All changes to `users` and `orders` tables → Kafka topics with full change events (before/after values)

**Example - Kafka to Elasticsearch (Sink Connector)**:
```json
{
  "name": "kafka-to-elasticsearch",
  "config": {
    "connector.class": "io.confluent.connect.elasticsearch.ElasticsearchSinkConnector",
    "topics": "order-events",
    "connection.url": "http://elasticsearch:9200",
    "type.name": "_doc",
    "key.converter": "org.apache.kafka.connect.storage.StringConverter",
    "value.converter": "io.confluent.connect.avro.AvroConverter",
    "value.converter.schema.registry.url": "http://schema-registry:8081"
  }
}
```
**Result**: All order events from Kafka → automatically indexed in Elasticsearch for search

---

## Kafka Notes 




---------------




## Q1. Difference Between Queue and Topic in Kafka

### Answer:

| Aspect                 | Queue (RabbitMQ)           | Topic (Kafka)            |
|------------------------|----------------------------|--------------------------|
| **Multiple consumers** | Each gets part of messages | Each gets ALL messages   |
| **Message retention**  | Until consumed             | Configurable (days/weeks) |
| **Replayability**      | ❌ Once consumed, gone      | ✅ YES - replay anytime   |
| **Partition/Scale**    | ❌ Single queue             | ✅ Multiple partitions    |
| **Speed**              | ~5-50ms latency            | ~1-10ms latency          |
| **Use case**           | Task distribution          | Event streaming          |

### Kafka Topic with Multiple Consumers:

```
Topic: "order-events" (with 3 partitions)

Publisher sends: "Order #1, #2, #3, #4, #5, #6"

Partition 1: [Order #1, #4]
Partition 2: [Order #2, #5]
Partition 3: [Order #3, #6]

Consumer Group A (Processing):
├─ Consumer A1 reads Partition 1 → Process @#1, #4
├─ Consumer A2 reads Partition 2 → Process #2, #5
└─ Consumer A3 reads Partition 3 → Process #3, #6

Consumer Group B (Analytics):
├─ Consumer B1 reads Partitions 1,2,3 → All messages
└─ (Gets copy of ALL messages)

Result: Consumer Group A distributes load
        Consumer Group B gets all messages

Later: New Consumer Group C can replay from:
└─ Offset 0 (from beginning) or last offset from 7 days ago
```

### Code Comparison:

**RabbitMQ Queue (Load Balance):**
```java
@Service
public class PaymentService {
    @RabbitListener(queues = "payment-queue")
    public void processPayment(PaymentEvent event) {
        // Multiple listeners on same queue
        // Each message processed by ONE listener only
    }
}
```

**Kafka Topic (Broadcast + Groups):**
```java
@Service
public class PaymentService {
    @KafkaListener(
        topics = "payment-events",
        groupId = "payment-group"
    )
    public void processPayment(PaymentEvent event) {
        // Multiple listeners in SAME group = load balance
        // Multiple different groups = each gets copy
    }
}

@Service
public class AnalyticsService {
    @KafkaListener(
        topics = "payment-events",
        groupId = "analytics-group"  // Different group!
    )
    public void analyzePayment(PaymentEvent event) {
        // Gets copy of SAME message
    }
}
```

---

## General Kafka Interview Questions (Quick Revision)

### 1) What is a Kafka topic and partition?
- A topic is a logical stream of records.
- A partition is an ordered, append-only log inside that topic.
- Ordering is guaranteed only within a single partition.

### 2) Why do Kafka consumers use a consumer group?
- Consumers in the same group split partitions for parallel processing.
- Each partition is consumed by only one consumer instance in a group at a time.
- Different groups can independently consume the same topic.

### 3) What is offset and where is it stored?
- Offset is the position of a consumed record inside a partition.
- Kafka stores committed offsets in the internal `__consumer_offsets` topic.

### 4) Difference between at-most-once, at-least-once, exactly-once?
- At-most-once: may lose data, no duplicates.
- At-least-once: no loss, duplicates possible.
- Exactly-once: each record affects result once (requires careful design and idempotency around external systems).

### 5) What causes rebalances and why are they risky?
- Triggers: consumer join/leave, heartbeat timeout, partition changes.
- Risk: short pauses, partition movement, duplicate processing during unstable periods.

### 6) How do you preserve ordering for one user/account?
- Use stable key-based partitioning (e.g., `accountId` as Kafka key).
- All events for that key go to the same partition and are consumed in order.

### 7) What is idempotency in Kafka consumers?
- Processing the same message multiple times should produce the same final business state.
- Typical method: unique `event_id` + dedup table/upsert logic.

### 8) How to handle poison messages?
- Retry with bounded attempts and backoff.
- Route failing records to Dead Letter Topic (DLT) with error metadata.
- Do not block a partition forever on one bad record.

### 9) What is consumer lag and why does it matter?
- Lag = latest offset - committed/processed offset.
- High lag means consumers are behind; user-visible delay risk increases.
- Track lag per partition, not only aggregate lag.

### 10) Why does increasing `concurrency` not always increase throughput?
- Effective parallelism is capped by partition count.
- If topic has 3 partitions, max 3 consumers can actively read in a group.

### 11) What are good producer reliability settings?
- `acks=all`
- `retries` > 0 with delivery timeout controls
- `enable.idempotence=true`
- Reasonable batching (`linger.ms`, `batch.size`) for throughput/latency balance

### 12) What is log compaction vs retention delete?
- Delete retention removes old records by time/size.
- Compaction keeps latest value per key (useful for state topics).

### 13) When to choose Kafka vs RabbitMQ?
- Kafka: high-throughput event streaming, replay, durable logs, analytics/event sourcing.
- RabbitMQ: complex routing, low-latency task queues, request/reply workflows.

### 13.5) What problems does Kafka solve, and what are the challenges/drawbacks of using Kafka?

#### Problems Kafka Solves:

1. **High-Throughput Event Streaming**
   - Processes millions of events per second with minimal latency.
   - Can handle massive data volumes that traditional queues cannot.

2. **Event Replay & Data Durability**
   - Messages persisted on disk for configurable retention (days/weeks/months).
   - Consumers can replay from any point in time without data loss.
   - Enables recovery from consumer failures without permanent data loss.

3. **Scalability & Multiple Independent Consumers**
   - Different consumer groups independently read ALL messages from a topic simultaneously.
   - Unlike queues where messages are delivered to one consumer, Kafka enables multiple independent use cases (analytics, processing, archival) from the same event stream.
   - Horizontal scaling via partitions: distribute load across multiple brokers and consumer instances.

4. **Immutable Event Log & Audit Trail**
   - Complete record of all events enables event sourcing and CQRS architectures.
   - Audit trails, compliance, and historical analysis.

5. **Producer-Consumer Decoupling**
   - Producers don't care if consumers are slow, offline, or non-existent.
   - Enables loosely coupled microservices architecture.

6. **Ordering Guarantees (Per-Partition)**
   - Messages within a partition maintain order, enabling stateful stream processing.

#### Challenges & Drawbacks of Using Kafka:

**1. Operational Complexity**
   - Requires cluster setup, monitoring, and careful configuration (ZooKeeper in older versions, KRaft in newer).
   - Steep learning curve for partition management, rebalancing strategies, offset management.
   - Debugging distributed failures across brokers is significantly harder than single-instance solutions like RabbitMQ.

**2. Consumer Lag & Monitoring Complexity**
   - If consumers fall behind, lag accumulates rapidly in high-throughput scenarios.
   - High lag means users experience delayed data (critical for real-time systems).
   - Lag monitoring is not automatic; requires explicit setup (per-partition tracking essential).
   - Catching up from high lag can take hours in massive pipelines, blocking business operations.

**3. Rebalancing Disruption**
   - When consumers join/leave, or brokers fail, the consumer group rebalances.
   - During rebalance: ALL consumers in the group pause processing (stop-the-world pause).
   - Rebalances can happen frequently if consumers are unstable → cascading pauses.
   - Risk of duplicate message processing during rebalances if consumers aren't idempotent.
   - Can be triggered unintentionally by bad configuration (too-short session timeouts).

**4. Message Ordering is Complex**
   - Ordering is ONLY guaranteed within a single partition.
   - To preserve order for a user/entity, must send all events to the same partition using a stable key.
   - If keys aren't consistent or partitions rebalance, ordering across partitions breaks.
   - Cross-partition ordering requires application-level coordination (expensive).

**5. Exactly-Once Semantics is Hard to Achieve**
   - Kafka supports transactional writes, but exactly-once end-to-end is difficult.
   - Requires idempotent consumers + careful transaction boundary design.
   - Most real-world systems use at-least-once with deduplication instead.

**6. High Storage & Network Requirements**
   - Kafka stores ALL messages on disk; retention of 30 days = massive disk footprint.
   - Replication (e.g., 3x) multiplies storage needs proportionally.
   - Network bandwidth for replication and inter-broker communication is significant.
   - Log compaction reduces storage but still requires space proportional to unique keys.
   - Cost increases with scale: storage, bandwidth, cluster replicas.

**7. Not Optimized for Low-Latency Task Queues**
   - Kafka's architecture prioritizes throughput over sub-millisecond latency.
   - For request-reply patterns or low-latency task distribution, RabbitMQ or Redis are more suitable.
   - Partitioning overhead and message batching can add 50-500ms latency.

**8. Partition Count Cannot Be Reduced**
   - Cannot decrease partitions after topic creation (can only add more).
   - Wrong initial partition count requires topic deletion = data loss or migration.
   - Adding partitions triggers rebalancing and temporary unavailability.
   - Too few partitions = cannot scale consumers; too many = operational overhead.

**9. Failure Recovery Complexity**
   - Broker failures briefly disrupt production until in-sync replicas (ISR) recover.
   - Network partitions can cause split-brain if quorum misconfigured.
   - Recovery from multiple simultaneous broker failures requires manual intervention.
   - Leader election adds latency during failover.

**10. Monitoring & Observability Overhead**
   - Not sufficient to just monitor aggregate lag; must track per-partition lag.
   - Consumer lag alone doesn't indicate root cause (slow processing vs. stuck consumer).
   - Requires investment in observability: Prometheus metrics, JMX, custom dashboards.
   - Must monitor: rebalance frequency/duration, ISR health, throughput, error rates, DLT depth.

**11. Schema Evolution & Compatibility**
   - Message format changes require coordination between producers and consumers.
   - Schema Registry adds dependency and complexity.
   - Handling version skew between old/new message formats requires careful planning.

**12. Cluster Coordination Overhead**
   - ZooKeeper (in older Kafka) can become a bottleneck.
   - Metadata synchronization and leader election add latency.
   - KRaft mode (newer) improves this but introduces different complexity.

**13. Not Ideal for Simple Use Cases**
   - Overkill for low-volume, occasional events.
   - Overkill for single-app scenarios needing simple async processing.
   - RabbitMQ, SQS, or Redis are simpler alternatives for basic queuing.

#### When Kafka is Overkill:
- Simple background job queue (use RabbitMQ, AWS SQS).
- Low-volume events (< 1K/sec).
- Single monolith needing async task processing.
- When storage and cluster management costs are critical constraints.
- When sub-100ms latency is required and you can't afford partitioning complexity.

#### Best Practices to Mitigate Drawbacks:
- **Partitioning**: Use stable keys (e.g., `userId`, `orderId`) to preserve ordering for entities.
- **Idempotency**: Implement idempotent consumer logic using `event_id` dedup to handle duplicates gracefully.
- **Monitoring**: Set up lag, rebalance, and error rate monitoring from day 1 (per-partition level).
- **Dead Letter Topics (DLT)**: Route poison messages to a separate topic so one bad record doesn't block processing.
- **Consumer Stability**: Keep consumer groups stable (avoid frequent scaling); tune heartbeat and session timeout carefully.
- **Message Compression**: Reduce network/storage footprint using compression (snappy, lz4, zstd).
- **Retention Policies**: Don't keep data forever; set appropriate retention based on business needs.
- **Schema Management**: Use Schema Registry, enforce compatibility checks, version messages properly.
- **Load Testing**: Test rebalancing behavior and lag recovery under realistic failure scenarios before production.

### 14) What is the role of schema registry?
- Central schema management (Avro/Protobuf/JSON Schema).
- Enforces compatibility and reduces producer-consumer contract breaks.

### 15) Top metrics to monitor in production Kafka apps?
- Consumer lag (per partition)
- Rebalance count/frequency
- Processing latency and throughput
- Error rate/DLT rate
- Broker ISR/under-replicated partitions

### Interview-ready 30-second close
"Kafka gives scalable, durable event streaming, but correctness depends on partitioning, offset strategy, and idempotent processing. I design for at-least-once delivery with dedup on the consumer side, preserve ordering via stable keys, monitor lag/rebalances aggressively, and use DLT plus schema governance for safe operations."

---



### Quick recall formula

**R-O-C-K-S**
- **R**eliability: DLT, retries, idempotency
- **O**rdering: key-based partitioning
- **C**ommit strategy: commit after durable processing
- **K**eep up: monitor and reduce lag
- **S**cale safely: partitions, concurrency, backpressure

---

## Q8. Kafka poisoned message: invalid JSON keeps retrying forever and blocks partition

### Problem Statement
Your Spring Boot consumer reads JSON from Kafka. A producer sends corrupted JSON. Jackson deserialization fails before your listener can process the record, offset is not committed, and the same bad record is fetched forever.

### Why this happens
- Deserialization fails at consumer/container level (before listener business logic).
- Without proper error strategy, Kafka keeps seeking/retrying same offset.
- Since partition ordering is strict, one bad record can block all later records in that partition.

### Correct production approach
1. Use `ErrorHandlingDeserializer` so deserialization exceptions are surfaced with metadata.
2. Configure `DefaultErrorHandler` with `DeadLetterPublishingRecoverer`.
3. Mark deserialization exceptions as non-retryable.
4. Publish bad record to DLT (dead-letter topic), then commit recovered offset.

### Spring Boot config (consumer)

```yaml
spring:
  kafka:
    consumer:
      enable-auto-commit: false
      key-deserializer: org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
      properties:
        spring.deserializer.key.delegate.class: org.apache.kafka.common.serialization.StringDeserializer
        spring.deserializer.value.delegate.class: org.springframework.kafka.support.serializer.JsonDeserializer
        spring.json.trusted.packages: "*"
```

### Error handler + DLT routing

```java
@Configuration
public class KafkaConsumerConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition())
        );

        // Retry 2 times, then send to DLT
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));

        // Do not retry deserialization/format problems
        errorHandler.addNotRetryableExceptions(
                org.springframework.kafka.support.serializer.DeserializationException.class,
                org.apache.kafka.common.errors.SerializationException.class,
                IllegalArgumentException.class
        );

        // After recovery to DLT, commit offset so partition continues
        errorHandler.setCommitRecovered(true);
        return errorHandler;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderEvent> kafkaListenerContainerFactory(
            ConsumerFactory<String, OrderEvent> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }
}
```

### DLT consumer (optional, recommended)

```java
@Service
public class OrderEventDltConsumer {

    @KafkaListener(topics = "order-events.DLT", groupId = "order-dlt-group")
    public void onDlt(ConsumerRecord<String, String> record) {
        // Persist for investigation, alert ops, or trigger replay workflow
        System.err.println("DLT message: " + record.value());
    }
}
```

### Interview-ready answer
"I treat invalid JSON as a poisoned message. In Spring Kafka I use `ErrorHandlingDeserializer` plus `DefaultErrorHandler` and `DeadLetterPublishingRecoverer`. Deserialization exceptions are non-retryable, the bad event is sent to `<topic>.DLT`, and recovered offsets are committed so the partition is not blocked."

---

## Q9. Batch Kafka consumer + DB crash after offset commit = permanent data loss

### Problem Statement
`@KafkaListener` receives a batch, writes to PostgreSQL using JPA, DB fails mid-batch, app crashes, but offsets were already committed.

Result: some records are never re-read -> permanent data loss.

### Why this happens
- Offsets are committed before DB transaction is durably committed.
- Kafka and PostgreSQL are separate systems; without careful ordering, you can acknowledge messages before persistence succeeds.

### Correct production strategy
1. Disable auto-commit.
2. Use manual acknowledgment for listener container.
3. Wrap DB writes in a transaction.
4. Acknowledge offsets **only after** successful DB commit.
5. Make writes idempotent (unique event id / upsert) because retries can happen.

### Container configuration

```java
@Configuration
public class KafkaBatchListenerConfig {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderEvent> batchKafkaListenerContainerFactory(
            ConsumerFactory<String, OrderEvent> consumerFactory,
            DefaultErrorHandler errorHandler
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);
        factory.setBatchListener(true);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }
}
```

```yaml
spring:
  kafka:
    consumer:
      enable-auto-commit: false
```

### Listener pattern (ack only after DB commit)

```java
@Service
public class OrderBatchConsumer {

    private final OrderRepository orderRepository;

    public OrderBatchConsumer(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    @KafkaListener(
            topics = "order-events",
            groupId = "order-consumer-group",
            containerFactory = "batchKafkaListenerContainerFactory"
    )
    public void consume(List<OrderEvent> events, Acknowledgment ack) {
        for (OrderEvent event : events) {
            // Idempotency required: e.g., unique(eventId) in DB
            orderRepository.save(OrderEntity.from(event));
        }

        // If DB transaction fails, exception is thrown and this line is never executed.
        // Offsets are not committed -> Kafka redelivers.
        ack.acknowledge();
    }
}
```

### Important design note
- This gives at-least-once semantics, not global XA exactly-once across Kafka + DB.
- To avoid duplicates on retry, enforce idempotency:
  - unique constraint on `event_id`, or
  - upsert, or
  - processed-events table.

### Consumer-end duplicate prevention (most reliable pattern)
Use an idempotent consumer with a DB unique key so the same event cannot be applied twice.

```sql
CREATE TABLE processed_events (
    event_id VARCHAR(100) PRIMARY KEY,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

```java
@Transactional
@KafkaListener(topics = "order-events", groupId = "order-consumer-group")
public void consume(OrderEvent event, Acknowledgment ack) {
    boolean firstTime = processedEventRepository.insertIfAbsent(event.getEventId());
    if (!firstTime) {
        // Duplicate delivery: safe to skip business write
        ack.acknowledge();
        return;
    }

    orderRepository.save(OrderEntity.from(event));
    ack.acknowledge(); // commit offset only after DB transaction succeeds
}
```

### Consumer-side checklist
1. Producer must send stable unique `eventId` (UUID/business id + version).
2. Consumer writes `eventId` into dedup store with unique constraint.
3. If duplicate key conflict occurs, skip business processing.
4. Commit Kafka offset only after DB transaction commit.
5. Keep retries enabled; idempotency absorbs re-delivery safely.

### Interview-ready answer
"Never commit Kafka offsets before DB commit. I use manual ack with `enable-auto-commit=false`, process batch inside a DB transaction, and call `ack.acknowledge()` only after successful commit. On failure, offsets stay uncommitted and Kafka retries; idempotent writes prevent duplicates."

---

## Q10. Multi-instance consumers process bank events out of order (withdraw before deposit)

### Problem Statement
You run 5 instances of a Spring Boot service. Events for the same user/account are processed concurrently across instances. For User A, `DEPOSIT 100` and `WITHDRAW 50` arrive, but withdrawal gets processed first and fails due to insufficient balance.

### Why this happens
- Ordering is guaranteed only **within a Kafka partition**.
- If events for one account are spread across partitions (or different queues), different instances can process them in parallel and reorder business sequence.

### Correct production design
1. Partition by business key (`accountId` or `userId`) at producer side.
2. Ensure both deposit and withdrawal for same account use the same key.
3. Keep consumer group parallelism by partitions, while preserving per-key order.
4. Add idempotency + version checks in DB for safety.

### Producer rule (critical)

```java
// Same accountId key -> same partition -> ordered consumption for that account
kafkaTemplate.send("bank-transactions", event.getAccountId(), event);
```

### Consumer rule

```java
@KafkaListener(topics = "bank-transactions", groupId = "bank-tx-group")
public void process(BankTransactionEvent event) {
    transactionService.apply(event);
}
```

With 5 instances:
- Partitions are distributed across instances for scale.
- But all messages for one `accountId` still go to one partition, so they stay ordered.

### DB consistency safeguards (must-have for banking)

```java
@Transactional
public void apply(BankTransactionEvent event) {
    // 1) Idempotency guard (eventId unique)
    if (processedEventRepository.existsByEventId(event.getEventId())) {
        return;
    }

    // 2) Lock/read account row safely (optimistic or pessimistic)
    Account account = accountRepository.findByIdForUpdate(event.getAccountId())
            .orElseThrow();

    if (event.getType() == TransactionType.DEPOSIT) {
        account.credit(event.getAmount());
    } else {
        account.debit(event.getAmount());
    }

    accountRepository.save(account);
    processedEventRepository.save(new ProcessedEvent(event.getEventId()));
}
```

### Optional advanced controls
- Use account-level sequence number (`eventSeq`) and reject/park gaps.
- Configure DLT for poison or permanently invalid events.
- Use transactional outbox on producer side to avoid DB/Kafka dual-write inconsistency.

### Interview-ready answer
"For financial events, I enforce per-account ordering by using `accountId` as Kafka message key so all account events land in the same partition. That preserves order even with many service instances. Then I add idempotency and DB locking/version checks, so retries or duplicates cannot corrupt balances."

---

## Q11. Slow processing (6 min) causes consumer eviction and rebalance storm

### Problem Statement
Your service polls a batch from Kafka. Each message calls a slow third-party API. Total processing takes ~6 minutes. Kafka removes the consumer from group and rebalances, causing instability across instances.

### Why this happens
- Kafka expects consumers to call `poll()` regularly.
- If time between polls exceeds `max.poll.interval.ms`, consumer is considered stuck.
- Broker revokes partitions -> group rebalance -> other instances pause/reassign -> throughput collapse.

### Correct production approach
1. Keep poll loop responsive (do not block it for long-running work).
2. Tune consumer limits to match real processing time.
3. Control batch size and concurrency to avoid oversized processing windows.
4. Protect downstream API with timeout, retry, and circuit breaker.

### Minimal config fix (stabilize first)

```yaml
spring:
  kafka:
    consumer:
      enable-auto-commit: false
      max-poll-records: 10
      properties:
        max.poll.interval.ms: 900000      # 15 min (must be > worst-case processing)
        session.timeout.ms: 45000
        heartbeat.interval.ms: 15000
```

### Better architecture fix (recommended)
- Poll quickly, hand off records to worker pool/internal queue.
- Acknowledge offset only after message processing completes.
- Apply backpressure (`pause` partitions when workers are full, `resume` when drained).

```java
@KafkaListener(topics = "payment-events", groupId = "payment-group")
public void consume(List<PaymentEvent> events, Acknowledgment ack) {
    // Process smaller batches, fail fast on slow downstream
    for (PaymentEvent event : events) {
        paymentProcessor.processWithTimeout(event); // includes timeout + retry + circuit breaker
    }
    ack.acknowledge(); // commit only after successful processing
}
```

### Downstream protection (critical)
- Strict per-call timeout (for example 2-5 seconds).
- Limited retries with exponential backoff.
- Circuit breaker fallback when third-party API degrades.
- Idempotent processing so retries/redelivery are safe.

### Interview-ready answer
"This happens because processing exceeds `max.poll.interval.ms`, so Kafka assumes the consumer is dead and rebalances the group. I fix it by reducing per-poll work (`max.poll.records`), setting `max.poll.interval.ms` above worst-case time, and redesigning to keep polling fast while processing asynchronously with manual ack/backpressure. I also protect slow APIs with timeout/retry/circuit breaker."

---

## Q12. How to prevent duplicate processing at Kafka consumer side?

### Problem Statement
Kafka consumers may receive the same message more than once (retries, rebalances, consumer crash after DB write but before offset commit).

### Key reality
- Kafka delivery is typically **at-least-once**.
- So consumer logic must be **idempotent**.

### Practical production strategy
1. Include a stable unique `eventId` in every message.
2. Keep a `processed_events` store (table/cache) keyed by `eventId`.
3. Process business write and dedupe marker in one DB transaction.
4. Commit/ack Kafka offset only after transaction success.
5. Use DB unique constraints as final safety net.

### Consumer-side idempotency pattern

```java
@Transactional
public void handle(OrderEvent event) {
    // Fast duplicate check
    if (processedEventRepository.existsByEventId(event.getEventId())) {
        return;
    }

    // Business update
    orderRepository.save(OrderEntity.from(event));

    // Mark processed in same transaction
    processedEventRepository.save(new ProcessedEvent(event.getEventId()));
}
```

### Table design (recommended)

```sql
CREATE TABLE processed_events (
  event_id VARCHAR(64) PRIMARY KEY,
  processed_at TIMESTAMP NOT NULL DEFAULT NOW()
);
```

If duplicate arrives, `event_id` unique key prevents reprocessing.

### Listener + offset discipline

```java
@KafkaListener(topics = "order-events", groupId = "order-group")
public void consume(OrderEvent event, Acknowledgment ack) {
    service.handle(event);   // idempotent logic
    ack.acknowledge();       // only after successful DB tx
}
```

### Extra hardening options
- Use upsert (`INSERT ... ON CONFLICT DO NOTHING`) for dedupe marker.
- Add short-lived Redis dedupe cache for very high throughput.
- Keep producer idempotence enabled (`enable.idempotence=true`) to reduce duplicates at source.
- For Kafka-to-Kafka pipelines, use transactional producer + read-process-write EOS.

### Interview-ready answer
"You cannot rely on Kafka to never redeliver. I make consumers idempotent using an eventId and a `processed_events` table with a unique key. Business update + dedupe marker run in one transaction, and offsets are acknowledged only after commit. This makes duplicate reads harmless."

---

## Q13. Long GC pause causes Kafka to think consumer is dead, partition reassigned, then old instance wakes up and writes duplicate data

### Problem Statement
During a 10-second GC pause, Kafka broker doesn't receive heartbeat for > `session.timeout.ms` interval. Broker kicks your consumer out and reassigns partition to another instance. GC ends, your original app wakes up, finishes processing its batch, and writes to DB. Meanwhile, the new instance is also writing for the same partition. Data corruption ensues.

### Root cause
- Long GC pauses block heartbeat thread.
- Consumer appears dead to broker (no poll/heartbeat in `session.timeout.ms`).
- Partition reassigned to another instance.
- Original consumer wakes up, unaware it's been evicted, writes as a "zombie."

### Prevention strategy
1. Tune GC to avoid long pauses (`-XX:MaxGCPauseMillis`).
2. Tune heartbeat/session timeout conservatively.
3. Detect zombie state before writing (check `isStillAssigned` or trap `NotMemberException`).
4. Use idempotent writes with dedupe table.

### Config tuning (first line of defense)

```yaml
spring:
  kafka:
    consumer:
      properties:
        session.timeout.ms: 30000          # Broker waits 30s before eviction
        heartbeat.interval.ms: 10000       # Heartbeat every 10s
        max.poll.interval.ms: 300000       # 5 min for processing
```

**GC tuning (JVM):**
```bash
java -XX:+UseG1GC -XX:MaxGCPauseMillis=200 \
     -Xmx2g -Xms2g \
     -jar application.jar
```

### Zombie detection pattern (Spring Kafka)

```java
@KafkaListener(topics = "order-events", groupId = "order-group")
public void consume(List<OrderEvent> events, 
                   ConsumerRecords<String, OrderEvent> records,
                   Acknowledgment ack) {
    
    for (OrderEvent event : events) {
        // Process but check zombie status before write
        processAndWrite(event);
    }
    
    // Safe ack only if still assigned
    try {
        ack.acknowledge();
    } catch (org.apache.kafka.common.errors.NotMemberForGroupException e) {
        // Consumer was evicted during processing -> partition reassigned
        // Do NOT write! Let new owner handle it.
        throw new IllegalStateException("Consumer is a zombie, partition reassigned", e);
    }
}

private void processAndWrite(OrderEvent event) {
    // Idempotent write (dedupe guard)
    if (processedEventRepository.existsByEventId(event.getEventId())) {
        return;
    }
    
    // Business logic
    orderRepository.save(OrderEntity.from(event));
    
    // Mark processed
    processedEventRepository.save(new ProcessedEvent(event.getEventId()));
}
```

### Advanced: heartbeat background thread safeguard

```java
@Configuration
public class KafkaHeartbeatConfig {
    
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderEvent> kafkaListenerContainerFactory(
            ConsumerFactory<String, OrderEvent> consumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        
        factory.setConsumerFactory(consumerFactory);
        
        // Heartbeat thread keeps running independently
        factory.getContainerProperties().setHeartbeatInterval(10_000);  // 10s
        
        return factory;
    }
}
```

### Last resort: transaction markers (Kafka exactly-once)

For mission-critical systems, use transactional producer + consumer transactions (EOS):
```java
spring.kafka.producer.transaction-id-prefix: order-producer
spring.kafka.consumer.isolation-level: read_committed
```

This makes Kafka broker itself prevent the zombie write by validating generation IDs.

### Interview-ready answer
"Long GC pauses can cause Kafka to evict a consumer, but it wakes up thinking it's still assigned and writes duplicate data. I prevent this by tuning heartbeat/session timeouts conservatively, keeping GC pauses short (`-XX:MaxGCPauseMillis`), and detecting zombie state before writing via `NotMemberException` catch or idempotent deduplication. For critical systems, I use Kafka transaction semantics (EOS) so the broker itself prevents zombie writes."

---

## Q14. Network glitch: producer sends message, doesn't get ACK, auto-retries, duplicate message sent, user charged twice

### Problem Statement
User clicks 'Pay'. Producer sends payment message to Kafka. Before ACK reaches producer, network glitch occurs. Producer's retry logic kicks in and sends the same message again. Kafka now has two identical messages. Both get processed → user charged twice.

### Root cause
- Producer sends message successfully (written to broker).
- Network failure before ACK returns to producer.
- Producer timeout or exception triggers automatic retry.
- Same message sent again.
- Two copies in Kafka → both consumed and processed.

### Correct production approach
1. **Producer idempotence** (`enable.idempotence=true`): Kafka broker deduplicates based on producer ID + sequence number.
2. **Transactional producer** (EOS): End-to-End Exactly-Once, with consumer coordination.
3. **Idempotent consumer** (already covered in Q12): DB-level dedupe as final safeguard.

### Solution 1: Producer Idempotence (simplest, recommended)

**Producer config:**
```yaml
spring:
  kafka:
    producer:
      acks: all                                 # Wait for all replicas
      retries: 2147483647                       # Retry indefinitely
      properties:
        enable.idempotence: 'true'              # Broker deduplicates
        max.in.flight.requests.per.connection: 5
```

**How it works:**
- Kafka broker tracks (producer ID, sequence number) for each message.
- If duplicate (same producer ID + sequence) arrives, broker rejects it.
- Producer retries are automatically deduplicated at broker level.

**Spring Boot producer:**
```java
@Service
public class PaymentService {
    
    @Autowired
    private KafkaTemplate<String, PaymentEvent> kafkaTemplate;
    
    public void processPayment(PaymentRequest request) {
        PaymentEvent event = new PaymentEvent(
            UUID.randomUUID().toString(),  // Stable event ID
            request.getAmount(),
            request.getUserId()
        );
        
        // Producer will retry on network glitch
        // Kafka broker deduplicates automatically
        kafkaTemplate.send("payment-events", request.getUserId(), event)
            .addCallback(
                success -> System.out.println("Payment sent: " + event.getEventId()),
                failure -> System.err.println("Payment failed: " + failure.getMessage())
            );
    }
}
```

**Important notes:**
- `enable.idempotence=true` requires `acks=all`.
- Guarantees exactly-once within a single producer instance.
- Does NOT handle producer crashes (that's where transactional producers help).

### Solution 2: Transactional Producer (exactly-once end-to-end)

**Producer config:**
```yaml
spring:
  kafka:
    producer:
      acks: all
      retries: 2147483647
      transaction-id-prefix: payment-producer-  # Unique per app instance
      properties:
        enable.idempotence: 'true'
```

**Transactional send:**
```java
@Service
public class PaymentService {
    
    @Autowired
    private KafkaTemplate<String, PaymentEvent> kafkaTemplate;
    
    @Transactional
    public void processPaymentTransactional(PaymentRequest request) {
        // DB update + Kafka send in one transaction
        Payment payment = paymentRepository.save(
            new Payment(request.getUserId(), request.getAmount())
        );
        
        PaymentEvent event = new PaymentEvent(
            payment.getId(),
            payment.getAmount(),
            payment.getUserId()
        );
        
        try {
            kafkaTemplate.send("payment-events", payment.getUserId(), event).get();
            // Transaction commits only if Kafka send succeeds
        } catch (Exception e) {
            // Transaction rolls back, payment record is deleted
            throw new RuntimeException("Payment failed", e);
        }
    }
}
```

**Consumer-side (read committed):**
```yaml
spring:
  kafka:
    consumer:
      isolation-level: read_committed  # Only read non-transactional messages
      properties:
        enable.auto.commit: false
```

**Consumer:**
```java
@KafkaListener(topics = "payment-events", groupId = "payment-group")
public void processPayment(PaymentEvent event, Acknowledgment ack) {
    // Only sees committed messages
    paymentProcessor.processPayment(event);
    ack.acknowledge();
}
```

### Solution 3: Combined: Transactional producer + Idempotent consumer

```java
@Service
public class PaymentProcessor {
    
    @Transactional
    public void processPayment(PaymentEvent event) {
        // Idempotency check (consumer-side Q12 pattern)
        if (processedPaymentRepository.existsByEventId(event.getEventId())) {
            return;  // Already processed
        }
        
        // Charge user
        chargeService.charge(event.getUserId(), event.getAmount());
        
        // Mark as processed
        processedPaymentRepository.save(new ProcessedPayment(event.getEventId()));
    }
}
```

### Comparison Table

| Approach | Producer Dedup | Consumer Dedup | End-to-End XO | Complexity |
|----------|---|---|---|---|
| **Idempotence only** | ✅ YES | ❌ NO | ❌ NO | ⭐ Low |
| **Transactional producer** | ✅ YES | ❌ NO | ✅ YES (if consumer read_committed) | ⭐⭐ Medium |
| **Both (Tx prod + Idempotent consumer)** | ✅ YES | ✅ YES | ✅ YES | ⭐⭐⭐ High |

For payment systems, use **Both**.

### Interview-ready answer
"Network glitches can cause duplicate messages if the producer retries after the message is written but before ACK returns. I fix this at the producer side with `enable.idempotence=true`, which makes Kafka deduplicate based on (producer ID, sequence number). For critical systems like payments, I also use transactional producers (`transaction-id-prefix`) with `read_committed` consumers, plus idempotent consumers (dedupe table) as final safeguard. This gives end-to-end exactly-once semantics."



````
This is the description of what the code block changes:
<changeDescription>
Add Q15 interview scenario on production emergency response for massive consumer lag with triage, scaling, and offset management strategies.
</changeDescription>

This is the code block that represents the suggested code change:
````markdown

---

## Q15. Production emergency: 10M message backlog (consumer 3 days behind), bad code deployed Friday, upstream failing Monday morning

### Problem Statement
Friday late afternoon: deploy bad code. By Monday morning: consumer group is 10 million messages behind. Fixing the bug and restarting isn't enough; processing linearly takes 3+ days. Upstream systems timing out waiting for processed data. Pressure is extreme.

### Root cause
Bad code may be:
- Infinite loops or very slow business logic
- External API timeouts without proper circuit breaker
- Incorrect error handling causing retries/reprocessing
- Database locks or query performance degradation

### Immediate triage (first 15 minutes)

**Assess the situation:**
```bash
# Check consumer lag
kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group payment-group --describe

# Example output:
# payment-group  payment-events  0  10000000  10000500  500  STABLE
#                                ^  ^         ^        ^    ^
#                              part current  log-end  lag   state
```

**Questions to answer in 5 minutes:**
1. Are old messages still valid to process? Or skip?
2. Is bug reproducible in current code or already fixed?
3. How long for each message? (old lag) vs (new performance after fix)?
4. Can we skip to recent messages (e.g., last 1 hour)?

### Strategy 1: Parallel Processing (Scale Consumers)

**Quickly increase consumer parallelism:**
```bash
# Scale from 2 to 10 consumers (if you have 10+ partitions)
kubectl scale deployment payment-consumer --replicas=10

# 10 parallel consumers = ~10x faster recovery (rough estimate)
# 3 days → ~8 hours
```

**Also increase per-consumer throughput:**
```yaml
spring:
  kafka:
    consumer:
      max-poll-records: 500          # Increase from 100
      properties:
        fetch.min.bytes: 1024        # Less frequent polls
        fetch.max.wait.ms: 500
```

### Strategy 2: Fast-Forward (Skip Old Messages)

**If old messages are no longer relevant:**
```bash
# Reset offset to latest
kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group payment-group --reset-offsets --to-latest --execute

# Result: Skip all 10M old messages, start fresh
# Recovery time: minutes instead of days
```

**Or set to a specific time (e.g., last 1 hour):**
```bash
kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group payment-group --reset-offsets \
  --to-datetime 2024-01-22T08:00:00.000 --execute
```

### Strategy 3: Dead-Letter / Discard Bad Messages

**If bug is in specific message types or causes exceptions:**
```java
@Configuration
public class EmergencyErrorHandler {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        // Skip bad messages after 1 retry
        DefaultErrorHandler handler = new DefaultErrorHandler(
            (record, ex) -> {
                log.error("Skipping message due to emergency: " + record, ex);
                // Do NOT throw; continue to next message
            },
            new FixedBackOff(0, 1)  // No retries
        );

        // All exceptions are non-retryable in emergency
        handler.addRetryableExceptions(Exception.class);
        handler.setCommitRecovered(true);
        return handler;
    }
}
```

### Strategy 4: Message Filtering / Sampling

**Process only critical messages, defer non-essential:**
```java
@Configuration
public class EmergencyFilterConfig {

    @Bean
    public ConsumerInterceptor<String, PaymentEvent> emergencyFilterInterceptor() {
        return new ConsumerInterceptor<String, PaymentEvent>() {
            @Override
            public ConsumerRecords<String, PaymentEvent> onConsume(
                    ConsumerRecords<String, PaymentEvent> records) {
                // Keep only high-value transactions
                return new ConsumerRecords<>(
                    records.records()
                        .stream()
                        .filter(r -> r.value().getAmount() > 1000)  // Skip small txns
                        .collect(Collectors.toList())
                );
            }

            @Override
            public void onCommit(Map<TopicPartition, OffsetAndMetadata> offsets) { }

            @Override
            public void close() { }

            @Override
            public void configure(Map<String, ?> configs) { }
        };
    }
}
```

### Strategy 5: Batch/Async Discard (Last Resort)

**If need to catch up instantly:**
```java
@Service
public class EmergencyRecovery {

    public void fastForwardConsumerGroup(String groupId, String topic) {
        // Admin API to advance offsets to latest
        Admin admin = Admin.create(adminProperties());

        ListOffsetsResult offsetsResult = admin.listOffsets(
            Map.of(new TopicPartition(topic, 0),
                   OffsetSpec.latest())
        );

        Map<TopicPartition, Long> latestOffsets = offsetsResult.all().get()
            .entrySet()
            .stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> e.getValue().offset()
            ));

        Map<TopicPartition, OffsetAndMetadata> offsetMap = latestOffsets.entrySet()
            .stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> new OffsetAndMetadata(e.getValue())
            ));

        admin.alterConsumerGroupOffsets(groupId, offsetMap);
        admin.close();
    }
}
```

### Decision Tree (What to Do)

```
Consumer 10M behind
    ↓
Are old messages still valid to process?
    ├─ NO (e.g., time-sensitive, expired)
    │  └─ RESET to latest or recent time
    │     Recovery: ~minutes ✅
    └─ YES (e.g., core business transactions)
       ├─ Is bug fixed?
       │  ├─ YES
       │  │  └─ SCALE consumers (2→10)
       │  │     + Increase batch size
       │  │     Recovery: ~8 hours ✅
       │  └─ NO (still investigating)
       │     └─ SKIP for now, resume later
       │        Recovery: ~weeks (accepted risk)
       └─ Can we process high-priority only?
          └─ FILTER critical messages
             Recovery: ~1 hour (partial) ✅
```

### Real-Time Monitoring During Recovery

```bash
# Watch lag continuously
watch -n 5 'kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group payment-group --describe | tail -1'

# Alert if recovery slows down
```

### Post-Mortem Prevention

1. **Better code review:** Catch slow algorithms.
2. **Staging validation:** Load test with realistic message volume.
3. **Circuit breakers:** Fail fast if downstream API slow.
4. **Consumer lag alerting:** Alert if lag > threshold (e.g., 1M).
5. **Graceful degradation:** Skip non-critical messages if lag detected.

### Interview-ready answer
"In a genuine emergency with 10M backlog, I don't linear-process. First, I assess: are old messages still valid? If no, I reset offset to latest and skip them (recovers in minutes). If yes and the bug is fixed, I scale consumers from 2→10 and increase batch sizes (recovers in ~8 hours). If still investigating the bug, I use emergency error handlers to skip poison messages and resume processing afterward. I monitor lag in real-time and post-incident implement consumer lag alerting and stress-test staging for throughput."


````
This is the description of what the code block changes:
<changeDescription>
Add Q16 interview scenario on flash sale backpressure handling with rate limiting, async queues, partition pause/resume, and circuit breakers.
</changeDescription>

This is the code block that represents the suggested code change:
````markdown

---

## Q16. Flash sale: 50K msg/sec from Kafka, but legacy ERP only handles 2K req/sec. How to prevent overwhelming downstream without losing messages?

### Problem Statement
Flash sale starts → Kafka topic floods with 50,000 messages/sec. Your Spring Boot consumer processes quickly, but the downstream legacy ERP system crashes if hit with > 2,000 requests/sec. You need to slow down your consumer to match ERP capacity while keeping Kafka messages safe (not losing them).

### Root cause
- **Throughput mismatch**: 50K in vs 2K out = 25x backlog per second.
- **No backpressure**: Consumer pulls fast, buffers explode, ERP crashes.
- **Synchronous calls**: Each message blocks until ERP responds.

### Correct production approach
1. **Rate limiter**: Enforce max 2,000 req/sec to ERP.
2. **Backpressure**: Pause Kafka partitions when buffer is full, resume when drained.
3. **Internal async queue**: Decouple Kafka polls from slow downstream.
4. **Circuit breaker**: Protect ERP from cascading failures.
5. **Metrics**: Monitor lag, queue depth, ERP response times.

### Strategy 1: Rate Limiting with Bucket4j

**Add dependency:**
```xml
<dependency>
    <groupId>com.github.vladimir-bukhtoyarov</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>7.6.0</version>
</dependency>
```

**Rate limiter config:**
```java
@Configuration
public class RateLimiterConfig {

    @Bean
    public Bucket erpRateLimiter() {
        // Max 2,000 requests per second
        Refill refill = Refill.intervally(2000, Duration.ofSeconds(1));
        Bandwidth limit = Bandwidth.classic(2000, refill);
        return Bucket4j.builder()
            .addLimit(limit)
            .build();
    }
}
```

**Consumer with rate limiting:**
```java
@Service
public class FlashSaleConsumer {

    private final Bucket rateLimiter;
    private final ERPClient erpClient;

    @Autowired
    public FlashSaleConsumer(Bucket rateLimiter, ERPClient erpClient) {
        this.rateLimiter = rateLimiter;
        this.erpClient = erpClient;
    }

    @KafkaListener(topics = "flash-sale-orders", groupId = "sale-group")
    public void consume(OrderEvent event) {
        // Block until we have capacity
        if (!rateLimiter.tryConsume(1)) {
            // Token bucket full, wait
            rateLimiter.asBlocking().consume(1);
        }

        // Now safe to call ERP
        erpClient.submitOrder(event);
    }
}
```

**Problem with above**: Blocking in consumer thread reduces throughput. Better approach:

### Strategy 2: Async Queue + Rate-Limited Worker Pool

**Decouple consumer from ERP calls:**
```java
@Configuration
public class AsyncOrderProcessing {

    @Bean
    public BlockingQueue<OrderEvent> orderQueue() {
        // Buffer orders between Kafka polls and worker threads
        return new LinkedBlockingQueue<>(5000);
    }

    @Bean
    public ExecutorService orderWorkerPool() {
        // 2K req/sec / assume 100ms per request = 200 parallel threads
        return Executors.newFixedThreadPool(250);
    }
}

@Service
public class FlashSaleConsumer {

    private final BlockingQueue<OrderEvent> orderQueue;
    private final Bucket rateLimiter;

    @Autowired
    public FlashSaleConsumer(BlockingQueue<OrderEvent> orderQueue, Bucket rateLimiter) {
        this.orderQueue = orderQueue;
        this.rateLimiter = rateLimiter;
    }

    @KafkaListener(topics = "flash-sale-orders", groupId = "sale-group")
    public void consume(OrderEvent event, ConsumerRecords<String, OrderEvent> records,
                       ListenerContainer container) {
        try {
            orderQueue.put(event);
        } catch (InterruptedException e) {
            // Queue full, pause partitions until buffer drains
            container.pause();
            try {
                orderQueue.put(event);  // Retry after pause
            } finally {
                container.resume();
            }
        }
    }
}

@Service
public class OrderProcessor {

    private final BlockingQueue<OrderEvent> orderQueue;
    private final ExecutorService workers;
    private final Bucket rateLimiter;
    private final ERPClient erpClient;

    @PostConstruct
    public void startProcessing() {
        // Start worker threads
        for (int i = 0; i < 250; i++) {
            workers.submit(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        OrderEvent event = orderQueue.take();

                        // Rate limit before sending to ERP
                        rateLimiter.asBlocking().consume(1);

                        // Send to ERP
                        erpClient.submitOrder(event);

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
        }
    }
}
```

### Strategy 3: Manual Partition Pause/Resume (Backpressure)

**Pause partitions when buffer is too full:**
```java
@Service
public class BackpressureManager {

    private final BlockingQueue<OrderEvent> orderQueue;
    private final ListenerContainer container;
    private static final int QUEUE_HIGH_WATER = 5000;
    private static final int QUEUE_LOW_WATER = 1000;

    @Scheduled(fixedDelay = 100)  // Check every 100ms
    public void manageBackpressure() {
        int queueSize = orderQueue.size();

        if (queueSize > QUEUE_HIGH_WATER && !container.isPaused()) {
            log.warn("Queue size: {}, pausing partitions", queueSize);
            container.pause();  // Stop polling from Kafka
        } else if (queueSize < QUEUE_LOW_WATER && container.isPaused()) {
            log.info("Queue size: {}, resuming partitions", queueSize);
            container.resume();  // Resume polling
        }
    }
}
```

### Strategy 4: Circuit Breaker for ERP Protection

**Protect ERP from cascading failures:**
```yaml
spring:
  cloud:
    circuitbreaker:
      resilience4j:
        enabled: true

resilience4j:
  circuitbreaker:
    instances:
      erp-service:
        registerHealthIndicator: true
        slidingWindowSize: 100
        minimumNumberOfCalls: 5
        permittedNumberOfCallsInHalfOpenState: 3
        automaticTransitionFromOpenToHalfOpenEnabled: true
        waitDurationInOpenState: 5s
        failureRateThreshold: 50

  retry:
    instances:
      erp-service:
        maxAttempts: 2
        waitDuration: 100
```

**ERP client with circuit breaker:**
```java
@Service
public class ERPClient {

    private static final Logger log = LoggerFactory.getLogger(ERPClient.class);

    @CircuitBreaker(name = "erp-service", fallbackMethod = "erpFailure")
    @Retry(name = "erp-service")
    public void submitOrder(OrderEvent event) {
        // Call legacy ERP
        log.info("Sending order to ERP: {}", event.getOrderId());
        // HTTP call to ERP
    }

    // Fallback when ERP circuit opens
    public void erpFailure(OrderEvent event, Exception ex) {
        log.error("ERP circuit open, requeueing order: {}", event.getOrderId());
        // Store in DLQ or buffer for retry
    }
}
```

### Strategy 5: Metrics & Observability

**Track key metrics:**
```java
@Service
public class MetricsPublisher {

    private final MeterRegistry meterRegistry;
    private final BlockingQueue<OrderEvent> orderQueue;
    private final Bucket rateLimiter;

    @Autowired
    public MetricsPublisher(MeterRegistry meterRegistry, BlockingQueue<OrderEvent> orderQueue,
                           Bucket rateLimiter) {
        this.meterRegistry = meterRegistry;
        this.orderQueue = orderQueue;
        this.rateLimiter = rateLimiter;
        initializeMetrics();
    }

    private void initializeMetrics() {
        // Queue depth gauge
        Gauge.builder("order.queue.depth", orderQueue::size)
            .description("Current size of order processing queue")
            .register(meterRegistry);

        // Available capacity gauge
        Gauge.builder("erp.rate.limit.available",
            () -> rateLimiter.getAvailableTokens())
            .description("Available tokens in rate limiter")
            .register(meterRegistry);

        // Alert thresholds
        Gauge.builder("order.queue.at_capacity",
            () -> orderQueue.size() > 8000 ? 1 : 0)
            .description("Is queue at high water mark?")
            .register(meterRegistry);
    }
}

// In your monitoring system, alert:
// - queue.depth > 8000 → queue backing up
// - erp.rate.limit.available = 0 → rate limiter exhausted
// - circuit breaker state = OPEN → ERP down
```

### Real-World Flow During Flash Sale

```
Kafka: 50K msg/sec
    ↓
Consumer polls fast
    ↓
Puts into queue (can hold 10K)
    ↓
Queue manager checks depth
    ├─ If depth > 5K: PAUSE partitions (Kafka buffers, not JVM)
    └─ If depth < 1K: RESUME partitions
    ↓
250 worker threads
    ├─ Rate limited to consume 1 token/request (max 2K/sec)
    ├─ Circuit breaker protects ERP
    └─ Call ERP with backoff
    ↓
ERP: 2K req/sec (safe)

Result:
- Kafka backlog absorbed at broker
- JVM queue never explodes
- ERP protected at 2K/sec
- No message loss
```

### Configuration for Flash Sale

```yaml
spring:
  kafka:
    consumer:
      max-poll-records: 500          # Pull max 500 at a time
      properties:
        max.poll.interval.ms: 300000 # 5 min (time to process 500)
        session.timeout.ms: 30000

order-processing:
  queue-capacity: 10000              # Buffer 10K orders
  queue-high-water: 5000             # Pause at 5K
  queue-low-water: 1000              # Resume at 1K
  worker-threads: 250                # Matches 2K/sec throughput
  erp-max-requests-per-sec: 2000
```

### Post-Flash Sale Cleanup

```java
@Service
public class FlashSaleMonitoring {

    public void reportMetrics() {
        // After flash sale ends, report:
        // - Peak queue depth reached
        // - Number of times we paused partitions
        // - How many messages were buffered vs dropped
        // - ERP latency during peak
        // - Any circuit breaker trips
    }
}
```

### Interview-ready answer
"50K msg/sec into a 2K req/sec system means extreme backpressure. I use a rate limiter (Bucket4j) capping outbound to 2K/sec, decouple Kafka polls from ERP calls using an internal async queue (10K capacity), and pause/resume Kafka partitions based on queue depth (high water at 5K, low at 1K). Circuit breaker protects the ERP from cascading failures. This way, Kafka buffers are safe at the broker, the JVM queue never explodes, and the legacy ERP stays protected at exactly 2K/sec throughput."

---

## Q17. Topic has only 3 partitions, but need 20 concurrent threads. If concurrency=20, what happens? How to safely achieve multi-threaded processing without breaking ordering?

### Problem Statement
You have a Kafka topic with only 3 partitions. You want to process messages at very high concurrency (20 parallel threads) to maximize throughput. You naively set `concurrency=20` in your `@KafkaListener`. What actually happens? And how do you achieve high concurrency safely while preserving ordering guarantees?

### Root Cause of the Naive Approach

**Kafka's partition-level ordering guarantee:**
- Ordering is guaranteed **within a single partition**.
- Each partition is assigned to at most ONE consumer per group.
- If you have 3 partitions, you can have AT MOST 3 active threads processing in parallel (one per partition).

**What happens with `concurrency=20` on 3 partitions:**
```java
@KafkaListener(
    topics = "orders",
    groupId = "order-group",
    concurrency = 20  // ← Requests 20 threads
)
public void consume(OrderEvent event) {
    processOrder(event);
}
```

**Kafka's response:**
```
Topic: orders (3 partitions)
    ↓
Consumer Group: order-group
    ├─ Partition 0 → assigned to thread 1
    ├─ Partition 1 → assigned to thread 2
    ├─ Partition 2 → assigned to thread 3
    ├─ Threads 4-20 → IDLE (no partitions to consume)

Result:
- Only 3 threads actually process messages
- 17 threads waste resources
- No ordering violation (each partition has 1 thread)
- Concurrency = 3 (limited by partition count)
```

### The Core Tradeoff: Partitions vs Concurrency vs Ordering

```
Kafka guarantees ordering within a partition via single-threaded consumption.

If you want:
├─ High ordering (strict message sequence) → 1 partition, 1 thread
├─ Higher throughput (more concurrency) → More partitions, more threads
└─ Maximum concurrency without more partitions → Async queue + local threading
```

### Solution 1: Increase Partitions (Simplest)

**Redesign topic with more partitions:**
```bash
# Recreate topic with 20 partitions (or more)
kafka-topics --bootstrap-server localhost:9092 \
  --topic orders --partitions 20 --replication-factor 3

# OR create new topic from start
kafka-topics --create --topic orders-v2 \
  --partitions 20 --replication-factor 3
```

**Now concurrency=20 works naturally:**
```java
@KafkaListener(
    topics = "orders-v2",
    groupId = "order-group",
    concurrency = 20  // ← Now 20 partitions, 20 threads active!
)
public void consume(OrderEvent event) {
    processOrder(event);  // Each thread processes its partition in order
}
```

**Ordering guarantee preserved:**
```
Topic: orders-v2 (20 partitions)
    ↓
Consumer Group: order-group
    ├─ Partition 0 → Thread 1 (orders in order)
    ├─ Partition 1 → Thread 2 (orders in order)
    ├─ ...
    ├─ Partition 19 → Thread 20 (orders in order)

Result:
- 20 threads active, high concurrency ✅
- Each partition maintains ordering ✅
- Cross-partition ordering NOT guaranteed ❌
```

**Important note:** Ordering is per-partition only. If two messages for the same logical entity (e.g., `userId=123`) land in different partitions, they can be processed out of order.

**Solution: Partition by business key (as in Q10):**
```java
// Producer: send all orders for same user to same partition
kafkaTemplate.send("orders-v2", userId.toString(), orderEvent);
// All userId=123 orders go to partition hash(123), processed in order
```

### Solution 2: Async Queue + Worker Pool (No Repartitioning)

**Use this when you can't repartition (e.g., production topic with existing data).**

Decouple Kafka polling (must stay single-threaded per partition) from processing (can be multi-threaded):

```java
@Configuration
public class AsyncOrderProcessing {

    @Bean
    public BlockingQueue<OrderEvent> orderQueue() {
        // Buffer orders between Kafka polls and worker threads
        return new LinkedBlockingQueue<>(5000);
    }

    @Bean
    public ExecutorService orderWorkerPool() {
        // 20 worker threads
        return Executors.newFixedThreadPool(20);
    }
}

@Service
public class OrderConsumer {

    private final BlockingQueue<OrderEvent> orderQueue;
    private final ExecutorService workers;

    @KafkaListener(
        topics = "orders",
        groupId = "order-group",
        concurrency = 3  // ← Still limited to 3 (one per partition)
    )
    public void consume(OrderEvent event) {
        // Fast: just queue it
        try {
            orderQueue.put(event);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @PostConstruct
    public void startWorkers() {
        // 20 worker threads process from queue asynchronously
        for (int i = 0; i < 20; i++) {
            workers.submit(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        OrderEvent event = orderQueue.take();
                        processOrder(event);  // Actual work here
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
        }
    }

    private void processOrder(OrderEvent event) {
        // Slow business logic, DB calls, external APIs
        logger.info("Processing order: {}", event.getOrderId());
    }
}
```

**Trade-off analysis:**

```
Partitions   Concurrency Queue Needed   Ordering          Complexity
─────────────────────────────────────────────────────────────────────
3            3           NO             Per-partition ✅  Low ⭐
3            20          YES (queue)    Per-partition ✅  Medium ⭐⭐
20           20          NO             Per-partition ✅  Low ⭐
```

### Solution 3: Ordered Batch Processing (Preserve Message Sequence)

**If you must process multiple messages in parallel AND preserve their sequence:**

```java
@Service
public class OrderConsumer {

    private final BlockingQueue<OrderBatch> batchQueue;

    @KafkaListener(
        topics = "orders",
        groupId = "order-group",
        concurrency = 3
    )
    public void consume(List<OrderEvent> batch) {
        // Send entire batch to be processed sequentially
        try {
            batchQueue.put(new OrderBatch(batch));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @PostConstruct
    public void startSequentialProcessor() {
        // Single thread processes batches in order
        // (alternative: 20 threads but each takes a batch to process items in order)
        new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    OrderBatch batch = batchQueue.take();
                    processBatch(batch);  // Sequential within batch
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }).start();
    }

    private void processBatch(OrderBatch batch) {
        // Process each message in order
        for (OrderEvent order : batch.getEvents()) {
            processOrder(order);
        }
    }
}

class OrderBatch {
    private List<OrderEvent> events;

    public OrderBatch(List<OrderEvent> events) {
        this.events = new ArrayList<>(events);  // Immutable copy
    }

    public List<OrderEvent> getEvents() {
        return events;
    }
}
```

### Solution 4: Message Grouping + Multi-Threading (Advanced)

**If different logical entities can be processed in parallel (e.g., different users):**

```java
@Service
public class OrderConsumerAdvanced {

    private final Map<String, BlockingQueue<OrderEvent>> userQueues =
        new ConcurrentHashMap<>();
    private final ExecutorService executors = Executors.newFixedThreadPool(20);

    @KafkaListener(topics = "orders", groupId = "order-group", concurrency = 3)
    public void consume(OrderEvent event) {
        String userId = event.getUserId();

        // Get or create queue for this user
        BlockingQueue<OrderEvent> userQueue = userQueues.computeIfAbsent(
            userId,
            key -> {
                BlockingQueue<OrderEvent> queue = new LinkedBlockingQueue<>();

                // Start dedicated processor for this user
                executors.submit(() -> processUserOrders(userId, queue));

                return queue;
            }
        );

        // Queue the order
        userQueue.offer(event);
    }

    private void processUserOrders(String userId, BlockingQueue<OrderEvent> queue) {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                OrderEvent order = queue.poll(1, TimeUnit.SECONDS);
                if (order != null) {
                    logger.info("Processing order for user {}: {}", userId, order.getId());
                    // Slow operation
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
```

**Guarantees:**
- Orders for same user are processed sequentially (per-user ordering) ✅
- Different users processed in parallel (high throughput) ✅
- Kafka partition ordering preserved ✅

### Comparison Matrix: When to Use Each Solution

```
Use Case                              Solution          Concurrency  Ordering   Complexity
─────────────────────────────────────────────────────────────────────────────────────
Can repartition topic                 Increase parts    20+          Per-part   ⭐
Cannot repartition, need 20-40x       Async queue      20+          Per-part   ⭐⭐
Must preserve exact order AND parallel Batch + queue   Limited      Total      ⭐⭐
Different entities can process        User sharding    20+          Per-user   ⭐⭐⭐
parallel
```

### Common Pitfall: Naive Thread Pool Inside Listener

❌ **DON'T do this:**
```java
@KafkaListener(topics = "orders", concurrency = 3)
public void consume(OrderEvent event) {
    // Submitting to thread pool inside listener breaks ordering!
    executorService.submit(() -> {
        processOrder(event);  // ❌ Can execute out of order
    });
}
```

**Why it's wrong:**
- Listener receives messages in order.
- But submitting to thread pool = non-deterministic execution order.
- One slow message can be overtaken by faster ones.
- Partition-level ordering guarantee is violated.

✅ **DO this instead:**
- Use dedicated queues per partition (explicit).
- OR submit entire batch together.
- OR use async patterns shown in Solutions 2-4.

### Configuration Best Practice

```yaml
spring:
  kafka:
    listener:
      # Depends on your strategy
      type: batch                        # Process in batches
      poll-timeout: 1000

    consumer:
      concurrency: 3                     # Match partition count on old topic
      max-poll-records: 500              # Batch size
      properties:
        max.poll.interval.ms: 300000
```

### Interview-ready answer
"With only 3 partitions and needing 20 concurrent threads, naive `concurrency=20` won't work — Kafka only assigns one thread per partition, so you'd have 17 idle threads. The best solution depends: (1) If you can repartition, increase to 20+ partitions and set concurrency accordingly, preserving per-partition ordering. (2) If not, decouple Kafka polling (stays at 3 threads) from processing using an internal async queue + 20-thread worker pool. (3) For critical use cases, use message-based sharding (e.g., per-user queues) to guarantee ordering per logical entity while achieving parallelism. Never submit Kafka listener work to a thread pool naively — that breaks ordering guarantees."

---

## Q18. Batch processing: 100 messages received, message #45 fails (DB exception), what happens to remaining 55? How to avoid reprocessing successful ones?

### Problem Statement
Spring Boot listener configured with `type: batch` receives 100 messages. Messages 1-44 process successfully and save to DB. Message #45 throws `SQLException` (duplicate key, timeout, etc.). What happens to:
- Messages 46-100? (Do they get skipped or reprocessed?)
- The Kafka offset? (Is it committed?)
- Messages 1-44? (Were they already committed, or rolled back?)
- Retries? (Will entire batch be retried forever?)

### Default Behavior (Problematic)

**Spring Kafka batch listener config:**
```yaml
spring:
  kafka:
    listener:
      type: batch          # ← Batch mode
      poll-timeout: 3000
    consumer:
      max-poll-records: 100  # Batch size
      enable-auto-commit: false
```

**Listener code:**
```java
@KafkaListener(topics = "orders", groupId = "order-group")
public void consume(List<OrderEvent> batch) {
    for (int i = 0; i < batch.size(); i++) {
        OrderEvent event = batch.get(i);
        orderRepository.save(event);  // ← Exception at i=44
    }
}
```

**What actually happens:**

```
Batch: [Msg 1, Msg 2, ..., Msg 44, Msg 45(FAIL), Msg 46, ..., 100: ✅]
    ↓
Processing:
├─ Msg 1-44: save() succeeds, but NOT committed yet (in transaction)
├─ Msg 45: save() throws SQLException
│  └─ Transaction ROLLS BACK
├─ Msg 46-100: never reached in loop
    ↓
Result:
├─ NO offset committed (batch failed)
├─ Msg 1-44 DB changes ROLLED BACK (no autocommit)
├─ Entire batch retried next poll
└─ **INFINITE LOOP** if Msg #45 always fails (poison message)
```

**The nightmare scenario:**

```
Retry 1: Process 1-44, fail at 45 → rollback → no offset commit
Retry 2: Process 1-44, fail at 45 → rollback → no offset commit
Retry 3: Process 1-44, fail at 45 → rollback → no offset commit
...
Consumer stuck forever. Partition blocked.
```

### Root Cause: All-or-Nothing Semantics

By default, Spring Kafka batch listeners use **transactional semantics**:
- All messages in batch processed in **one transaction**.
- If ANY message fails → entire batch rolled back.
- Offset NOT committed → batch retried.
- Successful messages reprocessed (if idempotency not enforced).

### Solution 1: Per-Message Error Handling (Recommended)

**Process each message independently, catch exceptions per-message:**

```java
@KafkaListener(
    topics = "orders",
    groupId = "order-group",
    containerFactory = "batchKafkaListenerContainerFactory"
)
public void consume(List<OrderEvent> batch, Acknowledgment ack) {
    int successCount = 0;

    for (int i = 0; i < batch.size(); i++) {
        try {
            OrderEvent event = batch.get(i);
            orderRepository.save(event);  // DB operation
            successCount++;
        } catch (Exception e) {
            log.error("Failed to process message at index {}: {}", i, e.getMessage());
            // Log the failure, but continue to next message
            // DO NOT rethrow, DO NOT break
        }
    }

    // After processing all, acknowledge if at least some succeeded
    if (successCount > 0) {
        log.info("Batch processed: {}/{} succeeded", successCount, batch.size());
        ack.acknowledge();  // Offset committed for processed batch
    } else {
        log.error("Entire batch failed, not acknowledging");
        // Let batch be retried (or send to DLQ)
    }
}
```

**Result:**
```
Batch: [Msg 1, ..., Msg 44: ✅, Msg 45: ❌, Msg 46, ..., 100: ✅]
    ↓
Processing:
├─ Msg 1-44: save() → DB ✅ (not in transaction with Msg 45)
├─ Msg 45: save() → exception, log, continue
├─ Msg 46-100: save() → DB ✅
├─ successCount = 99
    ↓
Result:
├─ Offset committed (99/100 messages persisted)
├─ Msg #45 never persisted (needs investigation)
├─ Msg 1-44, 46-100 safe in DB
└─ Next batch polling starts fresh (no infinite loop)
```

### Solution 2: Per-Message Transactions (Safer)

**Wrap each message in its own transaction:**

```java
@Service
public class OrderBatchProcessor {

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @KafkaListener(topics = "orders", groupId = "order-group")
    public void consume(List<OrderEvent> batch, Acknowledgment ack) {
        List<OrderEvent> failedMessages = new ArrayList<>();

        for (OrderEvent event : batch) {
            try {
                // Each message gets its own DB transaction
                transactionTemplate.executeWithoutResult(status -> {
                    orderRepository.save(event);
                });
            } catch (Exception e) {
                log.error("Failed to process event {}: {}", event.getId(), e.getMessage());
                failedMessages.add(event);
                // Continue to next event
            }
        }

        // Acknowledge successful messages
        if (failedMessages.isEmpty()) {
            log.info("All {} messages in batch processed", batch.size());
            ack.acknowledge();
        } else {
            log.warn("Batch had {} failures out of {}", failedMessages.size(), batch.size());
            // Option 1: Still acknowledge (accept partial loss)
            // ack.acknowledge();

            // Option 2: Send failed messages to DLQ manually
            for (OrderEvent failed : failedMessages) {
                sendToDLQ(failed);
            }
            ack.acknowledge();  // Acknowledge batch, failed ones in DLQ
        }
    }

    private void sendToDLQ(OrderEvent event) {
        // Send to dead-letter topic for manual review
        kafkaTemplate.send("orders.DLQ", event);
    }
}
```

**Key benefit**: Successful messages are immediately saved to DB (not rolled back). Failed ones can be sent to DLQ.

### Solution 3: Idempotent Processing + Batch Acknowledgment Strategy

**Combine idempotency with partial batch retry:**

```java
@Configuration
public class KafkaBatchConfig {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderEvent> batchKafkaListenerContainerFactory(
            ConsumerFactory<String, OrderEvent> consumerFactory,
            DefaultErrorHandler errorHandler
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);
        factory.setBatchListener(true);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }
}

@Service
public class IdempotentBatchProcessor {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @KafkaListener(
        topics = "orders",
        groupId = "order-group",
        containerFactory = "batchKafkaListenerContainerFactory"
    )
    public void processBatch(List<OrderEvent> batch, Acknowledgment ack) {
        for (OrderEvent event : batch) {
            processEventIdempotently(event);
        }
        // Acknowledge entire batch (successful & retried are idempotent)
        ack.acknowledge();
    }

    @Transactional
    private void processEventIdempotently(OrderEvent event) {
        // Check if already processed
        if (processedEventRepository.existsById(event.getId())) {
            log.debug("Event {} already processed", event.getId());
            return;
        }

        try {
            // Save order
            orderRepository.save(OrderEntity.from(event));

            // Mark as processed (atomic with save)
            processedEventRepository.save(new ProcessedEvent(event.getId()));

        } catch (Exception e) {
            log.error("Failed to process event {}: {}", event.getId(), e.getMessage());
            // Don't rethrow, don't mark as processed
            // Next batch retry will see it as unprocessed
        }
    }
}
```

**How it handles retries safely:**

```
Batch 1: [Event 1, Event 2, Event 3(FAIL), Event 4, Event 5]
    ↓
Processing:
├─ Event 1: Not in processed table → save + mark ✅
├─ Event 2: Not in processed table → save + mark ✅
├─ Event 3: DB error, NOT marked as processed ⚠️
├─ Event 4: Not in processed table → save + mark ✅
├─ Event 5: Not in processed table → save + mark ✅
├─ ack.acknowledge()  ← Offset committed
    ↓
Batch 2 (on retry of batch 1, or new batch):
    ├─ Event 1: Already in processed table → skip ✅
    ├─ Event 2: Already in processed table → skip ✅
    ├─ Event 3: Not processed yet → retry → (hopefully succeeds)
    ├─ Event 4: Already in processed table → skip ✅
    ├─ Event 5: Already in processed table → skip ✅

Result: No reprocessing of successful messages ✅
```

### Solution 4: Custom Error Handler + DLQ

**Separate failed messages to DLQ, continue batch:**

```java
@Configuration
public class BatchErrorHandler {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {

        // Send failed records to DLQ
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
            kafkaTemplate,
            (record, ex) -> {
                log.error("Sending record to DLT: {}", record, ex);
                return new TopicPartition(record.topic() + ".DLT", record.partition());
            }
        );

        // Don't retry individual records in batch
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(0, 0));

        // Mark all exceptions as non-retryable (handle via DLQ instead)
        handler.setCommitRecovered(true);

        return handler;
    }
}

@Service
public class OrderBatchListener {

    @KafkaListener(
        topics = "orders",
        groupId = "order-group",
        containerFactory = "batchKafkaListenerContainerFactory"
    )
    public void consume(List<OrderEvent> batch, Acknowledgment ack) {
        for (OrderEvent event : batch) {
            try {
                orderRepository.save(event);
            } catch (Exception e) {
                // Re-throw to let error handler send to DLQ
                throw new RuntimeException("Failed event: " + event.getId(), e);
            }
        }
        ack.acknowledge();
    }
}
```

**But there's a catch**: If you rethrow, the error handler sees it **per-message** (Spring converts batch failures to individual records). Better to integrate DLQ manually (Solution 3 approach).

### Solution 5: Batch with Chunking (Large Batches)

**For very large batches (10K+ messages), chunk them:**

```java
@Service
public class ChunkedBatchProcessor {

    private static final int CHUNK_SIZE = 100;

    @KafkaListener(topics = "orders", groupId = "order-group")
    public void consume(List<OrderEvent> batch, Acknowledgment ack) {

        // Split batch into smaller chunks
        for (int i = 0; i < batch.size(); i += CHUNK_SIZE) {
            int end = Math.min(i + CHUNK_SIZE, batch.size());
            List<OrderEvent> chunk = batch.subList(i, end);

            try {
                processChunk(chunk);
                log.info("Chunk [{}-{}] processed successfully", i, end);
            } catch (Exception e) {
                log.error("Chunk [{}-{}] failed: {}", i, end, e.getMessage());
                // Send chunk to DLQ or retry
                sendChunkToDLQ(chunk);
            }
        }

        ack.acknowledge();  // Acknowledge entire batch
    }

    @Transactional
    private void processChunk(List<OrderEvent> chunk) {
        for (OrderEvent event : chunk) {
            orderRepository.save(event);
        }
    }

    private void sendChunkToDLQ(List<OrderEvent> chunk) {
        for (OrderEvent event : chunk) {
            kafkaTemplate.send("orders.DLQ", event);
        }
    }
}
```

**Benefits:**
- Granular error handling (chunk vs entire batch)
- Easier to identify problem zones
- Partial retries less wasteful

### Decision Tree: Which Solution to Use

```
Batch processing with potential failures?
    ↓
Can you implement idempotency?
    ├─ YES → Use Solution 3 (idempotent + mark as processed)
    │        Safest, can acknowledge entire batch
    └─ NO (domain logic doesn't allow)
       ├─ Can tolerate partial data loss?
       │  ├─ NO (strict consistency needed)
       │  │  └─ Use Solution 2 (per-message transactions + DLQ)
       │  └─ YES (analytics, non-critical data)
       │     └─ Use Solution 1 (per-message try-catch)
       └─ Very large batches (10K+)?
          └─ Use Solution 5 (chunk + granular error handling)
```

### Configuration Comparison

```
Solution  Per-Message TX  Idempotency Table  DLQ  Complexity  Best For
─────────────────────────────────────────────────────────────────────
1         NO             NO                 NO   ⭐           Non-critical batches
2         YES            NO                 YES  ⭐⭐          Strict consistency
3         (Optional)     YES                YES  ⭐⭐          Production standard
4         NO             NO                 YES  ⭐⭐⭐        Framework-driven
5         Per-chunk      YES                YES  ⭐⭐⭐        Large batches 10K+
```

### Real Production Example (Recommended Pattern)

```yaml
spring:
  kafka:
    listener:
      type: batch
      poll-timeout: 3000
    consumer:
      max-poll-records: 500
      enable-auto-commit: false
      properties:
        max.poll.interval.ms: 300000
```

```java
@Service
public class ProductionBatchConsumer {

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @KafkaListener(
        topics = "orders",
        groupId = "order-group",
        containerFactory = "batchKafkaListenerContainerFactory"
    )
    public void consume(List<OrderEvent> batch, Acknowledgment ack) {

        List<OrderEvent> dlqMessages = new ArrayList<>();
        int successCount = 0;

        for (OrderEvent event : batch) {
            try {
                // Per-message transaction for isolation
                transactionTemplate.executeWithoutResult(status -> {
                    // Idempotency guard
                    if (processedEventRepository.existsById(event.getId())) {
                        log.debug("Event {} already processed", event.getId());
                        return;
                    }

                    // Business logic
                    orderRepository.save(OrderEntity.from(event));

                    // Dedupe marker (same transaction)
                    processedEventRepository.save(new ProcessedEvent(event.getId()));
                });

                successCount++;

            } catch (Exception e) {
                log.error("Failed to process event {}: {}", event.getId(), e.getMessage());
                dlqMessages.add(event);
                // Continue to next message
            }
        }

        // Log summary
        log.info("Batch processed: {}/{} succeeded", successCount, batch.size());

        // Send failures to DLQ
        for (OrderEvent failed : dlqMessages) {
            kafkaTemplate.send("orders.DLQ", failed);
        }

        // Always acknowledge (successes are safe, failures in DLQ)
        ack.acknowledge();
    }
}
```

### Interview-ready answer
"By default, if one message in a batch fails, the entire batch is rolled back and retried, causing successful messages to be reprocessed. I prevent this using idempotent processing: wrap each message in its own `@Transactional`, check if already processed via a `processed_events` table, save the business data, and mark it processed—all atomically. This way, if message #45 fails, messages 1-44 and 46-100 are already safely persisted and idempotency ensures retries don't duplicate them. Failed messages go to a DLQ for investigation, and I acknowledge the entire batch after processing all messages, so successful ones aren't lost."


````
This is the description of what the code block changes:
<changeDescription>
Add Q19: Comprehensive answer on Outbox Pattern for coordinating distributed state between MySQL and Kafka, addressing the exact scenario user described with implementation examples, alternatives, and decision trees.
</changeDescription>

This is the code block that represents the suggested code change:
````markdown

## Q19: Distributed State Mismatch - DB Succeeds, Kafka Network Drops

### The Problem
Your Spring Boot microservice processes a user registration:
1. Save user to MySQL → succeeds, commits
2. Publish `UserCreated` event to Kafka → in same method
3. Network glitch: DB write is durably written, but Kafka doesn't acknowledge before timeout
4. Result: **Database has user, but Kafka topic is missing the event**

Downstream services (email, analytics, recommendations) listening to `UserCreated` never receive the event → state mismatch. The system is now inconsistent.

The naive approach of wrapping both operations in `@Transactional` **doesn't help** because:
- MySQL and Kafka are separate systems (can't do 2-phase commit)
- Kafka doesn't participate in database transactions
- Network can fail after DB commits but before Kafka acks
- Rollback only rolls back DB, Kafka is already published (or queued)

### Root Cause
This is the classic **dual-write problem**: you're trying to atomically write to two independent systems (DB + message broker). When the network between them is unreliable, you can't guarantee both succeed or both fail together.

**Why it matters in production:**
- Users exist in DB but don't exist in the event stream → eventual consistency observers see incomplete state
- Replaying events for new subscribers won't include this user
- Analytics shows user exists but never was "created" in event stream
- Email service misses welcome emails for some users (invisible bug)

### Solution: The Outbox Pattern (Industry Standard)

Instead of dual-write (user + event), use **single write + async publish**:

1. **Single DB transaction**: Save user + insert event into `outbox` table (both in same TX)
2. **Separate process**: Polls outbox table and publishes to Kafka asynchronously
3. **Coordination**: After Kafka acks, mark as published in outbox (or delete row)
4. **Durability**: If publisher crashes, it resumes from last checkpoint → no events lost

**Key insight**: DB is source of truth for events; Kafka is eventually consistent replica.

#### Implementation: Outbox Table

```sql
CREATE TABLE outbox (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id VARCHAR(36) UNIQUE,  -- idempotency key
    event_type VARCHAR(100),       -- e.g., 'UserCreated'
    payload JSON,                  -- serialized event
    published BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    INDEX idx_published (published, created_at)
);
```

#### Spring Boot Outbox Pattern Implementation

```java
@Entity
@Table(name = "outbox")
@Data
@NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String eventId;         // UUID for idempotency

    private String eventType;       // "UserCreated", "UserDeleted", etc.

    @Column(columnDefinition = "JSON")
    private String payload;         // JSON serialized event

    private boolean published;      // Transaction coordination flag

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime publishedAt;
}

// Repository
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    // Find unpublished events for polling
    List<OutboxEvent> findByPublishedFalseOrderByCreatedAtAsc(Pageable page);

    // Check idempotency
    Optional<OutboxEvent> findByEventId(String eventId);
}

// User registration service - ATOMIC with database
@Service
@RequiredArgsConstructor
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional  // Single DB transaction for both operations
    public void registerUser(UserRegistrationRequest request) {
        // 1. Save user
        User user = User.builder()
            .email(request.getEmail())
            .name(request.getName())
            .createdAt(LocalDateTime.now())
            .build();
        User savedUser = userRepository.save(user);

        // 2. Insert event into outbox (SAME TRANSACTION)
        UserCreatedEvent event = new UserCreatedEvent(
            savedUser.getId(),
            savedUser.getEmail(),
            savedUser.getName(),
            Instant.now()
        );

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setEventId(UUID.randomUUID().toString());
        outboxEvent.setEventType("UserCreated");
        outboxEvent.setPayload(objectMapper.writeValueAsString(event));
        outboxEvent.setPublished(false);
        outboxEvent.setCreatedAt(LocalDateTime.now());

        outboxRepository.save(outboxEvent);

        // Both writes succeed or both fail - atomically
    }
}

// Periodic polling service - publishes outbox events to Kafka
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    @Scheduled(fixedRate = 1000)  // Poll every 1 second
    @Transactional
    public void publishPendingEvents() {

        // Find unpublished events (in order)
        List<OutboxEvent> pending = outboxRepository
            .findByPublishedFalseOrderByCreatedAtAsc(
                Pageable.ofSize(100)  // Batch 100 at a time
            );

        for (OutboxEvent outbox : pending) {
            try {
                // Publish to Kafka (async send)
                kafkaTemplate.send(
                    outbox.getEventType().toLowerCase() + "-events",  // Topic: user-created-events
                    outbox.getEventId(),  // Key: event ID ensures ordering
                    outbox.getPayload()   // Value: JSON payload
                ).addCallback(
                    result -> markAsPublished(outbox),  // Success
                    ex -> logPublishFailure(outbox, ex)  // Failure (will retry)
                );

            } catch (Exception e) {
                log.error("Failed to publish outbox event {}: {}", outbox.getId(), e.getMessage());
                // Don't mark as published - will retry next poll
            }
        }
    }

    @Transactional
    private void markAsPublished(OutboxEvent outbox) {
        outbox.setPublished(true);
        outbox.setPublishedAt(LocalDateTime.now());
        outboxRepository.save(outbox);
        log.info("Outbox event {} published successfully", outbox.getId());
    }

    private void logPublishFailure(OutboxEvent outbox, Throwable ex) {
        log.warn("Kafka publish failed for outbox event {}: {}. Will retry next poll.",
                 outbox.getId(), ex.getMessage());
    }
}

// Consumer side: receives from Kafka with exactly-once idempotency
@Component
@RequiredArgsConstructor
@Slf4j
public class UserCreatedEventConsumer {

    private final EmailService emailService;
    private final ProcessedEventRepository processedRepository;

    @KafkaListener(topics = "user-created-events", groupId = "email-service")
    @Transactional
    public void onUserCreated(UserCreatedEvent event, Acknowledgment ack) {

        // Idempotency guard (using event ID from outbox)
        if (processedRepository.existsById(event.getId())) {
            log.debug("Event {} already processed", event.getId());
            ack.acknowledge();
            return;
        }

        try {
            // Send welcome email
            emailService.sendWelcomeEmail(event.getEmail(), event.getName());

            // Mark as processed (atomic with email logic)
            processedRepository.save(new ProcessedEvent(event.getId()));

            ack.acknowledge();

        } catch (Exception e) {
            log.error("Failed to process UserCreated event: {}", e.getMessage());
            // Don't ack - Kafka will retry
        }
    }
}
```

### Why Outbox Pattern Works

| Scenario | Outcome |
|----------|---------|
| **DB succeeds, Kafka down** | Outbox row inserted successfully. Publisher polls it later when Kafka is up → event published → no data loss |
| **DB fails, Kafka up** | Transaction rolls back, outbox row never inserted. Kafka never receives event → consistent |
| **Both fail** | Transaction rolls back, neither DB nor outbox updated → atomic failure |
| **Publisher crashes mid-publish** | Kafka has the message (async sent), but DB not marked published yet. Next poll will republish (idempotent) → handled by consumer deduplication |
| **Consumer crashes** | Event stays in Kafka topic, consumer restarts from checkpoint → reprocessed (idempotent by event ID) → no loss |

### Alternative Approaches (and why Outbox is better)

#### 1. **Saga Pattern (Compensating Transactions)**
```java
// Anti-pattern: Complex, eventual consistency window
@Transactional
public void registerUser(UserRegistrationRequest request) {
    User user = userRepository.save(...);

    try {
        kafkaTemplate.send("user-events", event).get();  // Blocking!
    } catch (Exception e) {
        // Compensating TX: delete user to maintain consistency
        userRepository.deleteById(user.getId());
        throw e;
    }
}
```
**Problems:**
- Double work (publish + potential delete)
- Still has a window where DB written, Kafka not yet sent
- Cascading compensation failures (delete fails? now you're worse off)
- Blocking `.get()` kills throughput

#### 2. **Dual-Write without Outbox**
```java
// Anti-pattern: No atomicity at all
user = userRepository.save(...);     // Succeeds
kafkaTemplate.send(...);              // Then fails → now inconsistent
```
**Problems:**
- Both can partially fail independently
- No recovery mechanism
- Classic distributed system failure

#### 3. **Spring Cloud Stream with Transactional Binder**
```java
@StreamListener("input")
@SendTo("output")
public UserCreatedEvent process(UserCreatedEvent event) {
    userService.register(event);
    return event;  // Framework publishes downstream
}
```
**Benefit:** Framework coordinates DB + Kafka transactions
**Drawback:** Tightly couples to Spring Cloud, overkill for simple case, less control

### Decision Tree: When to Use What

```
Are you coordinating DB + message broker?
├─ YES: Use OUTBOX PATTERN
│   ├─ Highest reliability
│   ├─ No external dependencies
│   ├─ Exactly-once semantics
│   └─ Industry standard (PayPal, Uber, Amazon)
│
└─ NO: Simple case (event-only publisher)
    └─ Just publish to Kafka directly
        └─ No DB written, so no state mismatch risk
```

### Common Implementation Details

**1. Idempotency key in outbox:**
```java
outboxEvent.setEventId(UUID.randomUUID().toString());  // Unique constraint
// If network glitch causes duplicate Kafka publish, consumer deduplicates by this ID
```

**2. Ordering guarantee:**
```java
kafkaTemplate.send(
    topic,
    outbox.getEventId(),  // Partition key = event ID
    payload
);
// All events for same user (same key) go to same partition → ordered
```

**3. Polling optimization:**
```java
@Scheduled(fixedRate = 1000)
public void publishPendingEvents() {
    // Index on (published=false, created_at) makes this query fast
    List<OutboxEvent> pending = outboxRepository
        .findByPublishedFalseOrderByCreatedAtAsc(
            Pageable.ofSize(100)  // Batch 100 at a time
        );
}
```

**4. Cleanup strategy (optional, for storage):**
```java
@Scheduled(cron = "0 0 2 * * *")  // Daily at 2 AM
public void archivePublishedEvents() {
    // Delete published events older than 7 days
    // Keep for 7 days for audit trail
    outboxRepository.deleteByPublishedTrueAndPublishedAtBefore(
        LocalDateTime.now().minusDays(7)
    );
}
```

### Interview-ready answer
"The Outbox Pattern solves this by making the database the source of truth for all events. Instead of dual-write (user + event), I save the user and insert the event into an outbox table—both in the same database transaction, so they're atomic. A separate polling service reads unpublished events and publishes them to Kafka asynchronously. If the DB succeeds but Kafka is down, the event sits in the outbox and gets published later when Kafka recovers. If the DB fails, the outbox row never gets inserted. This guarantees that the database and Kafka stay in perfect sync: every event in Kafka came from a user row in the DB. For extra safety, consumers use event IDs to deduplicate, so even if the outbox publisher sends the same event twice (network glitch), the consumer processes it only once. This is exactly-once semantics across two independent systems."


````
This is the description of what the code block changes:
<changeDescription>
Add Q20: Kafka Rebalance Cleanup - Handle cache invalidation during partition reassignment with ConsumerRebalanceListener, thread-safe cleanup, metrics, and production patterns.
</changeDescription>

This is the code block that represents the suggested code change:
````markdown

## Q20: Kafka Rebalance Cleanup - Cache Invalidation During Partition Reassignment

### The Problem
Your microservice maintains an in-memory cache of user sessions read from a Kafka topic (`user-sessions`):
- Instance A is assigned partitions 0-1 → loads session data into cache
- Consumer rebalance triggers (new instance added, or Instance A crashes)
- Rebalance completes: partitions 0-1 assigned to Instance B, Instance A gets nothing
- **But Instance A still has stale session data in memory**

Result: If another service queries Instance A's cache before shutdown, it gets stale sessions that Instance A no longer owns → inconsistency.

**Why it's dangerous:**
```
User clicks "logout" on login service (reads via Instance B, partition 1)
Instance B invalidates session in Kafka (revokes session event)
Instance A still has old session in cache
    ↓
Another service queries Instance A for session
Instance A returns stale cached session → User appears still logged in
Security vulnerability + state inconsistency
```

### Root Cause
Kafka rebalance is **not transparent to consumer logic**. Your code holds references to data from partitions, but the broker reassigns those partitions to other instances. Without explicit cleanup, your local memory is now out of sync with reality.

### Kafka Rebalance Lifecycle

**Key insight**: Kafka gives you two hooks to manage this:

```
STABLE STATE                 REBALANCE TRIGGERED          NEW STABLE STATE
───────────────────         ──────────────────────────   ──────────────────
Instance A                  Generation.id → mismatch
├─ Partition 0 ✅           
├─ Partition 1 ✅           onPartitionsRevoked()        Instance B
└─ Cache:                   ├─ Stop processing           ├─ Partition 0 ✅
   {user1, user2}          ├─ **CLEANUP CACHE** ← HERE   ├─ Partition 1 ✅
                            ├─ Commit offsets           └─ Cache:
                            └─ Release resources           (loads fresh)

                            onPartitionsAssigned()
                            ├─ Load new partitions      Instance A
                            ├─ Build fresh cache       ├─ Partition 2 ✅
                            └─ Resume processing       └─ Cache:
                                                          {user3, user4}
```

### Spring Kafka Solution: Session Cache with Explicit Cleanup

**Track which partitions you own, invalidate on revocation:**

```java
@Service
@Slf4j
public class UserSessionCacheService {
    
    // Cache: userId → SessionData
    private final ConcurrentHashMap<String, SessionData> sessionCache = new ConcurrentHashMap<>();
    
    // Partition ownership tracking
    private final ConcurrentHashMap<Integer, Set<String>> partitionToUserIds = new ConcurrentHashMap<>();
    
    // Lock to coordinate cache operations during rebalance
    private final ReentrantReadWriteLock mutex = new ReentrantReadWriteLock();
    
    @KafkaListener(
        topics = "user-sessions",
        groupId = "session-cache-group"
    )
    public void consumeSessionEvents(
            ConsumerRecord<String, String> record,
            @Header(KafkaHeaders.RECEIVED_PARTITION_ID) int partition
    ) {
        mutex.readLock().lock();
        try {
            SessionData session = parseSession(record.value());
            String userId = session.getUserId();
            
            // Add to cache AND track partition ownership
            sessionCache.put(userId, session);
            partitionToUserIds.computeIfAbsent(partition, k -> ConcurrentHashMap.newKeySet())
                .add(userId);
            
            log.debug("Cached session for user {} from partition {}", userId, partition);
            
        } finally {
            mutex.readLock().unlock();
        }
    }
    
    public Optional<SessionData> getSession(String userId) {
        mutex.readLock().lock();
        try {
            return Optional.ofNullable(sessionCache.get(userId));
        } finally {
            mutex.readLock().unlock();
        }
    }
    
    // Called by rebalance listener
    public void onPartitionsRevoked(Collection<TopicPartition> revokedPartitions) {
        mutex.writeLock().lock();
        try {
            for (TopicPartition tp : revokedPartitions) {
                int partition = tp.partition();
                
                // Get all users cached from this partition
                Set<String> userIds = partitionToUserIds.getOrDefault(partition, Collections.emptySet());
                
                // Remove them from cache (no longer authoritative)
                for (String userId : userIds) {
                    sessionCache.remove(userId);
                    log.warn("Invalidated cached session for user {} (partition {} revoked)", 
                             userId, partition);
                }
                
                // Remove partition tracking
                partitionToUserIds.remove(partition);
            }
            
            log.info("Cache cleanup complete: {} entries invalidated", 
                     revokedPartitions.size());
            
        } finally {
            mutex.writeLock().unlock();
        }
    }
    
    public void onPartitionsAssigned(Collection<TopicPartition> assignedPartitions) {
        mutex.writeLock().lock();
        try {
            // Prepare fresh state for assigned partitions
            for (TopicPartition tp : assignedPartitions) {
                partitionToUserIds.putIfAbsent(tp.partition(), ConcurrentHashMap.newKeySet());
            }
            
            log.info("Ready for new partition assignments: {}", assignedPartitions);
            
        } finally {
            mutex.writeLock().unlock();
        }
    }
}

@Configuration
@RequiredArgsConstructor
public class RebalanceCallbackConfig {
    
    private final UserSessionCacheService cacheService;
    
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        
        factory.setConsumerFactory(consumerFactory);
        
        // Register callback
        factory.getContainerProperties().setConsumerRebalanceListener(
            new ConsumerRebalanceListener() {
                @Override
                public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
                    cacheService.onPartitionsRevoked(partitions);
                }
                
                @Override
                public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
                    cacheService.onPartitionsAssigned(partitions);
                }
            }
        );
        
        return factory;
    }
}
```

### Solution: Enhanced Cache with Metrics

```java
// Session data model
@Data
@AllArgsConstructor
public class SessionData {
    private String userId;
    private String sessionToken;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private boolean active;
}

// Enhanced cache service with validation and metrics
@Service
@Slf4j
public class UserSessionCacheServiceEnhanced {
    
    private final ConcurrentHashMap<String, SessionData> sessionCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Set<String>> partitionOwnership = new ConcurrentHashMap<>();
    private final SessionRepository sessionRepository;
    private final MeterRegistry meterRegistry;
    private final ReentrantReadWriteLock cacheLock = new ReentrantReadWriteLock();
    
    private AtomicInteger cacheHits = new AtomicInteger(0);
    private AtomicInteger cacheMisses = new AtomicInteger(0);
    private AtomicInteger invalidationsDuringRebalance = new AtomicInteger(0);
    
    public UserSessionCacheServiceEnhanced(SessionRepository sessionRepository, MeterRegistry meterRegistry) {
        this.sessionRepository = sessionRepository;
        this.meterRegistry = meterRegistry;
        initializeMetrics();
    }
    
    private void initializeMetrics() {
        Gauge.builder("session.cache.size", sessionCache::size)
            .description("Number of sessions in cache")
            .register(meterRegistry);
        
        Gauge.builder("session.cache.hits", cacheHits::get)
            .description("Total cache hits")
            .register(meterRegistry);
        
        Gauge.builder("session.cache.misses", cacheMisses::get)
            .description("Total cache misses")
            .register(meterRegistry);
    }
    
    @KafkaListener(topics = "user-sessions", groupId = "session-cache-group")
    public void consumeSessionEvents(ConsumerRecord<String, String> record) {
        cacheLock.readLock().lock();
        try {
            SessionData session = deserializeSession(record.value());
            sessionCache.put(session.getUserId(), session);
            
            // Track ownership
            int partition = record.partition();
            partitionOwnership.computeIfAbsent(partition, k -> ConcurrentHashMap.newKeySet())
                .add(session.getUserId());
            
            log.debug("Cached session {} from partition {}", session.getUserId(), partition);
            
        } finally {
            cacheLock.readLock().unlock();
        }
    }
    
    // Read-through cache: check local first, then DB if miss
    public SessionData getSessionWithValidation(String userId, String sessionToken) {
        cacheLock.readLock().lock();
        try {
            SessionData cached = sessionCache.get(userId);
            
            if (cached != null) {
                // Validate cached data matches session token
                if (cached.getSessionToken().equals(sessionToken)) {
                    cacheHits.incrementAndGet();
                    log.debug("Cache hit for user {}", userId);
                    return cached;
                } else {
                    log.warn("Session token mismatch for user {}, cache stale?", userId);
                    cacheMisses.incrementAndGet();
                }
            } else {
                cacheMisses.incrementAndGet();
            }
            
        } finally {
            cacheLock.readLock().unlock();
        }
        
        // Cache miss or mismatch: check database as source of truth
        return sessionRepository.findByUserIdAndSessionToken(userId, sessionToken)
            .map(sessionEntity -> {
                SessionData data = sessionEntity.toSessionData();
                
                // Opportunistically update cache if we own this user
                cacheLock.readLock().lock();
                try {
                    sessionCache.put(userId, data);
                } finally {
                    cacheLock.readLock().unlock();
                }
                
                return data;
            })
            .orElse(null);
    }
    
    // Called during rebalance BEFORE partitions revoked
    public void onPartitionsRevoked(Collection<TopicPartition> revokedPartitions) {
        long startTime = System.currentTimeMillis();
        
        cacheLock.writeLock().lock();
        try {
            for (TopicPartition tp : revokedPartitions) {
                int partition = tp.partition();
                Set<String> ownedUserIds = partitionOwnership.getOrDefault(partition, Collections.emptySet());
                
                // Remove all cached entries for users in revoked partitions
                for (String userId : ownedUserIds) {
                    sessionCache.remove(userId);
                    invalidationsDuringRebalance.incrementAndGet();
                }
                
                partitionOwnership.remove(partition);
                
                log.info("Invalidated {} sessions from partition {} during rebalance", 
                         ownedUserIds.size(), partition);
            }
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("Rebalance cleanup completed in {}ms, {} sessions invalidated", 
                     duration, invalidationsDuringRebalance.get());
            
        } finally {
            cacheLock.writeLock().unlock();
        }
    }
    
    public void onPartitionsAssigned(Collection<TopicPartition> assignedPartitions) {
        cacheLock.writeLock().lock();
        try {
            for (TopicPartition tp : assignedPartitions) {
                partitionOwnership.putIfAbsent(tp.partition(), ConcurrentHashMap.newKeySet());
            }
            
            log.info("Ready for new assignments: {}", assignedPartitions);
            
        } finally {
            cacheLock.writeLock().unlock();
        }
    }
    
    private SessionData deserializeSession(String json) {
        // Implementation
        return null;
    }
}
```

### Configuration for Production

```yaml
spring:
  kafka:
    consumer:
      group-id: session-cache-group
      enable-auto-commit: true
      properties:
        # Rebalance tuning
        heartbeat.interval.ms: 10000          # Heartbeat every 10s
        session.timeout.ms: 30000             # Evict after 30s no heartbeat
        max.poll.interval.ms: 300000          # 5 min for processing
        
logging:
  level:
    org.apache.kafka.clients.consumer: WARN   # Reduce noise
    org.springframework.kafka: DEBUG          # See rebalance events
```

### Why This Pattern Works

```
Timeline                     Action                          Cache State
──────────────────────────────────────────────────────────────────────────
STABLE                       Instance A owns [0, 1]         Cache: {u1, u2}
                             Instance B owns [2, 3]

REBALANCE STARTS             Broker detects change
T=0                          Calls onPartitionsRevoked

T=100ms                      Instance A cleans cache ✅      Cache: {} (cleared)
                             for partitions [0, 1]          
                             Lock acquired during cleanup

T=150ms                      onPartitionsAssigned             Cache: ready for
                             Instance A owns [2]              new data
                             Instance B owns [0, 1, 3]

STABLE                       New partition assigned           Cache: {u3} from
T=200ms+                     Listener receives [0,1] msgs    natural refill
                             from Instance B's partitions
                             (NOT from stale cache)

Result: No stale reads ✅, New cache built from fresh msgs ✅
```

### Common Pitfalls & Solutions

**❌ Pitfall 1: Not using rebalance callback**
```java
// WRONG: Cache never cleaned on rebalance
@KafkaListener(topics = "user-sessions")
public void consume(String msg) {
    cache.put(msg);  // Stale after rebalance!
}
```
✅ **Solution**: Use ConsumerRebalanceListener

**❌ Pitfall 2: Blocking operations in onPartitionsRevoked**
```java
// WRONG: Long cleanup can timeout
@Override
public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
    for (String userId : largeSet) {
        externalService.invalidateSession(userId);  // RPC call!
    }
}
```
✅ **Solution**: Async background task or fast local cache clear

**❌ Pitfall 3: Not handling concurrent reads during cleanup**
```java
// WRONG: Race condition
@Override
public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
    sessionCache.clear();  // What if consumer is reading right now?
}
```
✅ **Solution**: Use ReentrantReadWriteLock (write lock for cleanup, read lock for reads)

**❌ Pitfall 4: Pre-loading cache in onPartitionsAssigned**
```java
// WRONG: Defeats cache efficiency
@Override
public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
    for (TopicPartition tp : partitions) {
        loadFromDatabaseForPartition(tp);  // Slow, unnecessary
    }
}
```
✅ **Solution**: Let listener naturally refill cache as records arrive

### Interview-ready answer
"During Kafka rebalance, partitions are revoked from one consumer and assigned to another, but the original consumer's in-memory cache remains stale. I handle this using Spring Kafka's `ConsumerRebalanceListener`, specifically the `onPartitionsRevoked()` callback, which fires BEFORE partitions are taken away. In that callback, I track which users were cached from each partition (using a map of partition ID → user set), and when revoked, I remove all cached entries for those users. I use a `ReentrantReadWriteLock` to ensure cache reads during this cleanup don't see inconsistent state. I also track partition ownership so I only invalidate what I actually owned. The key insight: **DB is source of truth, cache is optional**—stale cache is always wrong, so aggressively invalidate during rebalance. For extra safety, I can pause the listener during rebalance so external queries see an error rather than stale data."

---

## Q21. Kafka Transactional Outbox

### Problem Statement
You must update business data in MySQL and publish an event to Kafka in one flow (for example, `OrderPlaced`).
If direct dual-write is used:
1. DB commit succeeds
2. Kafka publish fails (timeout/network)

Now DB and Kafka are inconsistent.

### Core Idea
The **transactional outbox** avoids dual-write by writing both:
- business row (`orders`)
- outbox row (`outbox_events`)

inside the **same DB transaction**.

A separate publisher process reads outbox rows and publishes to Kafka.
So the atomic boundary is the DB transaction, not DB+Kafka together.

### Outbox Table

```sql
CREATE TABLE outbox_events (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  event_id VARCHAR(64) NOT NULL UNIQUE,
  aggregate_type VARCHAR(64) NOT NULL,
  aggregate_id VARCHAR(64) NOT NULL,
  event_type VARCHAR(64) NOT NULL,
  payload JSON NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'NEW',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  published_at TIMESTAMP NULL,
  INDEX idx_outbox_status_created (status, created_at)
);
```

### Spring Boot Write Path (Atomic)

```java
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void placeOrder(PlaceOrderRequest req) {
        Order order = orderRepository.save(
            Order.create(req.getCustomerId(), req.getAmount())
        );

        OrderPlacedEvent event = new OrderPlacedEvent(
            UUID.randomUUID().toString(),
            order.getId().toString(),
            order.getCustomerId().toString(),
            order.getAmount(),
            Instant.now()
        );

        OutboxEvent outbox = OutboxEvent.builder()
            .eventId(event.eventId())
            .aggregateType("Order")
            .aggregateId(order.getId().toString())
            .eventType("OrderPlaced")
            .payload(objectMapper.writeValueAsString(event))
            .status("NEW")
            .build();

        outboxRepository.save(outbox);
    }
}
```

### Publish Path Option A: Polling Publisher

```java
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void publishNewEvents() {
        List<OutboxEvent> batch = outboxRepository
            .findTop200ByStatusOrderByCreatedAtAsc("NEW");

        for (OutboxEvent e : batch) {
            try {
                kafkaTemplate.send("order-events", e.getAggregateId(), e.getPayload()).get();
                e.setStatus("PUBLISHED");
                e.setPublishedAt(LocalDateTime.now());
            } catch (Exception ex) {
                log.warn("Outbox publish failed for {}: {}", e.getEventId(), ex.getMessage());
                // Keep status NEW for retry in next cycle
            }
        }
    }
}
```

### Publish Path Option B: CDC (Debezium)
- Application only inserts into `outbox_events`.
- Debezium reads MySQL binlog and streams outbox changes.
- Kafka Connect writes to target Kafka topic.
- Usually better throughput and lower app complexity than custom poller.

### Exactly-Once and Duplicates
Transactional outbox gives **at-least-once publish** from outbox to Kafka. Duplicates are still possible (for example, publish succeeded but status update failed).
So consumers must remain idempotent:
- include `event_id`
- dedupe with `processed_events(event_id PK)`

### Failure Scenarios
| Scenario | Result |
|---|---|
| DB tx fails | No business row, no outbox row |
| DB tx succeeds, Kafka down | Outbox row remains NEW, retried later |
| Kafka publish succeeds, app crashes before status update | Event may be republished, consumer dedupe handles it |
| Consumer crash after DB write before offset commit | Kafka retries, consumer dedupe handles it |

### When to Use
Use transactional outbox when:
- one request updates DB and must emit an integration event
- event loss is unacceptable
- DB is the source of truth

### Interview-ready answer
"Kafka transactional outbox solves the dual-write problem by moving atomicity to the database. In one DB transaction, I save business data and an outbox event row. A separate relay process (poller or Debezium CDC) publishes outbox rows to Kafka and marks them published. If Kafka is down, rows stay in outbox and retry later, so no event is lost. Since relay can publish duplicates in edge failures, consumers stay idempotent using `event_id` deduplication."

---

## Q22. Consumer Lag Explosion (100K -> 20M Overnight)

### Scenario
Consumer lag suddenly grows from 100K to 20M overnight.

This is usually a throughput imbalance:

```
Producer ingress rate > Consumer processing rate
```

but the real interview focus is: how you isolate root cause fast and pick the right fix.

### Step 1: Classify the Failure in 10-15 Minutes

First answer one question: **Did producers speed up, or did consumers slow down?**

```bash
kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group payment-group --describe
```

Check over time (not single snapshot):
- Lag slope (is it still increasing?)
- Per-partition skew (one hot partition vs all partitions)
- Consumer group state (`STABLE`, `REBALANCING`, `DEAD`)

### Root Cause Decision Matrix

| Signal | Likely Cause | Immediate Action |
|---|---|---|
| Producer throughput spikes, consumer stable | Traffic event / upstream burst | Scale consumers, protect downstream |
| Producer normal, consumer throughput drops | Slow code, DB/API bottleneck | Profile consumer path, reduce latency |
| Frequent rebalances | GC pauses, poll interval exceeded, crashes | Stabilize consumer config and runtime |
| One partition has most lag | Key skew / hot key | Re-key strategy, partition redesign |
| CPU low but lag high | Thread starvation, lock contention, blocked IO | Thread dump + dependency latency check |

### Step 2: Metrics You Must Check

#### Kafka / Consumer Group
- `records-lag` and `records-lag-max` (per partition)
- `records-consumed-rate`
- `fetch-rate`, `fetch-latency-avg`
- `rebalance-rate-per-hour`
- `assigned-partitions` per instance

#### Application
- Message processing latency (p50/p95/p99)
- DB query latency and connection pool utilization
- External API latency/error rate (if called in listener)
- GC pause time, heap pressure, thread pool queue depth
- Error/DLQ rate spikes

#### Producer
- `records-sent-rate`
- Retry rate / request timeout rate
- Compression/batch settings changes in latest deploy

### Step 3: Consumer Slow vs Producer Spike

#### Case A: Producer Spike (Consumers healthy)
If producer rate jumped (for example, campaign/nightly batch):
- Scale consumer replicas up to partition count limit
- Increase `max.poll.records` carefully
- Use backpressure if downstream is fragile
- Optionally prioritize critical events

#### Case B: Consumer Slowdown (Producer unchanged)
If consumer fell behind due to its own issues:
- Identify bottleneck stage (deserialization -> business logic -> DB/API -> commit)
- Remove blocking operations from listener thread
- Add bounded async worker pool + pause/resume
- Optimize hot DB queries, connection pool, retries, circuit breakers

### Step 4: Scaling and Partition Limits

Important interview point:

```
Max active consumers in one group <= partition count
```

If topic has 6 partitions, running 20 consumers will leave 14 idle.

So scaling options are:
1. **Scale instances up to partition count** (quick win)
2. **Increase partition count** (medium-term; re-evaluate key strategy)
3. **Improve per-consumer throughput** (code/config tuning)

### Step 5: Tactical Recovery Playbook

1. Freeze risky deploys / rollback bad release
2. Stabilize rebalances (`max.poll.interval.ms`, `session.timeout.ms`, GC tuning)
3. Scale consumers to partition ceiling
4. Reduce per-record latency (timeouts + retry budgets)
5. If backlog contains expired/low-value events, consider offset fast-forward with business approval
6. Enable temporary lag alerts every 5 minutes until normalized

### Example Config Tuning (Safe Starting Point)

```yaml
spring:
  kafka:
    consumer:
      enable-auto-commit: false
      max-poll-records: 200
      properties:
        max.poll.interval.ms: 600000
        session.timeout.ms: 30000
        heartbeat.interval.ms: 10000
```

Tune with metrics, not guesses.

### Common Mistakes
- Scaling consumers above partition count and expecting linear gain
- Only monitoring total lag, not per-partition lag
- Ignoring rebalance storms (which can create lag by themselves)
- Keeping slow external API calls in listener thread
- Retrying poison messages infinitely without DLT

### Interview-ready answer
"For lag exploding from 100K to 20M, I first separate producer spike vs consumer slowdown using lag slope, consumed rate, produced rate, and per-partition lag. If producers spiked, I scale consumers up to partition limit and protect downstream with backpressure. If consumers slowed, I profile the pipeline (deserialize, business logic, DB/API, commit), remove blocking from listener threads, and fix bottlenecks. I always check rebalance frequency, GC pauses, and `max.poll.interval.ms` because instability can create artificial lag. Finally, I validate partition constraints—consumer concurrency cannot exceed partition count—and if needed I redesign partitioning and improve per-consumer throughput."

---




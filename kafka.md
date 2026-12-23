# Kafka Notes (Corrected, Pointer Style)

## 1) Basic Concepts

- Kafka is a distributed event streaming platform.
- An event is a business fact, for example:
  - `order-created`
  - `payment-success`
  - `driver-location-updated`
- A topic is a named stream of events.
- Topic is similar to a log stream and sometimes compared with a message queue.
- Topic is not exactly the same as a DB table.
- Kafka stores records in append-only log format.
- Kafka guarantees ordering only within a single partition.

## 2) Basic Operational Commands

- To check whether Docker containers are up:

```bash
docker compose ps
```

- To inspect Kafka directories/files on a server:

```bash
ls -l
```

- Docker commands to interact with Kafka inside container:

```bash
# List all topics
docker exec kafka1 kafka-topics --bootstrap-server localhost:9092 --list

# Describe a specific topic
docker exec kafka1 kafka-topics --bootstrap-server localhost:9092 --describe --topic my-topic

# Create a topic inside Docker container
docker exec kafka1 kafka-topics --bootstrap-server localhost:9092 --create --topic my-topic --partitions 3 --replication-factor 2
```

- These commands are operational/Linux commands, not Kafka concepts themselves.

## 3) Broker and Controller

- A Kafka server is called a broker.
- Broker responsibilities:
  - Store topic partitions.
  - Handle producer writes and consumer reads.
- Controller responsibilities:
  - Manage metadata.
  - Handle leader election.
  - Manage partition assignments.
  - Does not serve normal client read/write traffic.
- In KRaft mode, one controller leader is active at a time.
- If controller fails, another eligible node is elected.
- In small setups, roles can be combined with `process.roles=broker,controller`.
- In production, separating broker and controller roles is usually better for resilience.

## 3a) Broker-Controller Architecture and Metadata Flow

- **Problem Broker Solves**: Brokers store the actual data in commit log files (append-only format).
- **Problem Controller Solves**: Controllers maintain the "brain" or metadata of the cluster.
- **What metadata includes**:
  - Which topics exist in the system.
  - How many partitions each topic has.
  - Which brokers are alive or dead.
  - Which broker is leader for each partition.
  - In-sync replica (ISR) assignments.
- **Broker doesn't inherently know** these facts without the controller.
- **Producer metadata request flow**:
  1. Producer wants to send message to a topic.
  2. Producer requests metadata from any broker.
  3. Broker responds with cached metadata or fetches from controller.
  4. Producer learns: partition count, leader broker for each partition.
  5. Producer decides partition based on key or partitioning strategy.
  6. Producer sends message directly to leader broker of chosen partition.
- **Why this architecture**:
  - Separates concerns: brokers store data, controller manages cluster state.
  - Brokers don't waste CPU on election or metadata sync.
  - Single source of truth for metadata (the controller).
  - Scaling: add more brokers without changing controller logic.
- **KRaft (Kafka Raft)** is the implementation that makes this work:
  - KRaft is a distributed consensus algorithm.
  - Ensures controller metadata is consistent across the cluster.
  - Replaces old ZooKeeper dependency for metadata management.

## 4) Failure Handling and Cluster Behavior

- If one broker fails due to OOM or crash:
  - Cluster can still continue if replication is configured correctly.
  - Leader for affected partition may move to an in-sync replica.
  - Producers and consumers continue after metadata refresh/retry.
- A topic itself does not "die" because one broker fails.
- Availability depends on:
  - replication factor,
  - in-sync replicas (ISR),
  - producer ack settings,
  - number of surviving brokers.
- Good production settings:
  - `replication.factor >= 3`
  - `min.insync.replicas >= 2`
  - producer `acks=all`

## 5) Scale and Throughput

- How many requests one broker can handle depends on:
  - CPU,
  - memory,
  - disk throughput,
  - network,
  - message size,
  - number of partitions,
  - replication,
  - producer/consumer settings.
- There is no single fixed request number for every Kafka node.
- If load increases, Kafka is usually scaled by:
  - adding more brokers,
  - increasing partitions,
  - tuning producer and consumer configs.
- Kafka is designed for:
  - high throughput,
  - low latency,
  - horizontal scaling,
  - distributed storage.

## 6) Topic Creation in Production

- In real production systems, topics are usually created by:
  - Platform/DevOps automation,
  - Infrastructure as code,
  - Admin APIs,
  - startup automation scripts.
- Auto topic creation is often disabled in strict environments.
- Usually you run Kafka CLI commands from Kafka `bin` directory, or you use full path to the script.

## 7) Correct CLI Commands

```bash
./kafka-topics.sh --bootstrap-server localhost:9092 --create --topic order-events --partitions 3 --replication-factor 2
./kafka-topics.sh --bootstrap-server localhost:9092 --list
./kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic order-events
```

```bash
./kafka-console-producer.sh --bootstrap-server localhost:9092 --topic demo-topic
```

```bash
./kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic demo-topic --from-beginning
```

```bash
./kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic demo-topic --group payment-service --property print.offset=true --property print.timestamp=true
```

## 8) Producer Notes

- Producer sends records to Kafka topic partitions.
- Producer can decide partition in different ways:
  - If key is present, same key usually goes to same partition.
  - If key is absent, partition is chosen by producer strategy.
- Producer tuning examples:
  - `linger.ms`: wait for a short time to allow batching before send.
  - `batch.size`: max bytes collected in a batch buffer.
  - `acks=all`: stronger durability.
- Kafka stores everything as bytes.
- Kafka client libraries use serializers/deserializers.
- For Java objects:
  - JSON with Jackson is common for simple use cases.
  - Avro or Protobuf with Schema Registry is better for strong schema management.

## 9) Consumer Notes

- Consumer pulls records from broker.
- Consumer does not send message-by-message ACK like RabbitMQ style.
- Consumer progress is tracked by committed offsets.
- Kafka clients use serializers/deserializers; for Java objects, JSON (for example Jackson) is common.
- for complex java object serialization, consider using Avro or Protobuf with schema registry.

## 10) Retention and Offsets

- Kafka stores records based on retention policy such as `log.retention.*`.
- Common default retention is 7 days, but it depends on configuration.
- Kafka keeps data even if consumer already read it, until retention cleanup happens.
- Offset is an increasing sequence number per partition.
- Offset is not global for the whole topic; it is per partition.
- Offsets can be printed in console consumer with `print.offset=true`.
- Timestamps can be printed with `print.timestamp=true`.
- Kafka tracks consumer group offsets internally, usually in `__consumer_offsets`.

## 11) Consumer Groups

- A consumer group is a logical group of service instances.
- Within one consumer group, one partition is assigned to only one consumer instance at a time.
- This prevents duplicate processing inside the same group.
- If no `group.id` is provided (or console consumer is used without `--group`), it behaves like an anonymous/ephemeral consumer.
- Anonymous consumer group means:
  - It is not a stable application group for long-running processing.
  - Offsets are not reliably reused for production workflow.
  - It is mainly useful for one-time reading/debugging.
- Important clarification:
  - Consumer groups are not manually pre-created on broker side.
  - Group is created dynamically when a consumer joins with a `group.id`.
  - If no group is provided, a random/temporary group id is typically generated by the consumer client/tool.
  - Broker then treats that id as a normal consumer group and manages it.
- Example stable group command:

```bash
./kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic demo-topic \
  --property print.offset=true \
  --group payment-service
```

## 12) Anonymous Consumer Group

- If no `group.id` is provided, or console consumer is used without `--group`, it behaves like an anonymous/ephemeral consumer.
- Anonymous consumer group means:
  - it is not a stable application group,
  - it is mostly useful for one-time read/debugging,
  - it is not recommended for production workflow tracking.
- Important clarification:
  - consumer groups are not manually pre-created on broker side,
  - group is created dynamically when consumer joins with a `group.id`,
  - if no group is provided, a random/temporary group id is typically generated by the consumer client/tool,
  - broker then treats that id as a normal consumer group and manages it.
- Because the group id changes between runs, consumer may read again from beginning depending on consumer settings and committed offsets.

## 13) Partitions

- Partition is the actual storage unit where records are stored.
- A topic is divided into one or more partitions.
- Inside one partition:
  - records are appended in immutable log form,
  - records remain ordered by offset.
- **Partitions are independent**:
  - Each partition is a separate log file on disk.
  - Ordering is **only** guaranteed within a single partition.
  - Records from different partitions have no global ordering.
  - Each partition can be on a different broker.
- **Persistence**: All records are persisted in commit log files:
  - Located on the broker's disk where partition leader resides.
  - Append-only format (immutable once written).
  - Data persists even after consumer reads it (retention policy governs cleanup).
- **Offset assignment**:
  - Each record in a partition is assigned a sequential number called **offset**.
  - Offset starts from 0 and increments for each record in that partition.
  - Offsets are per-partition, not per-topic (different partitions have independent offset sequences).
  - Example: partition 0 has offsets 0,1,2...; partition 1 also has offsets 0,1,2...
- Partitions help with:
  - scalability,
  - parallel consumption,
  - distribution of load across brokers.
- Increasing partitions improves parallelism, but ordering is only preserved inside each partition.

- Example topic with partitions:

```bash
./kafka-topics.sh \
  --bootstrap-server localhost:9092 \
  --topic order-events \
  --create \
  --partitions 2 \
  --replication-factor 2
```

- If topic has 2 partitions:
  - each partition has one leader,
  - leaders may be on different brokers,
  - followers are replicas on other brokers.

## 14) Producer Key and Partition Routing - Partitioning Strategies

### Partitioning with Key (Hash-Based)

- If producer sends message **with a key**:
  - Producer computes hash of the key.
  - Hash value determines which partition receives the message.
  - **Same key always maps to same partition** (deterministic).
  - This preserves ordering for related records.
  - Example: all events for `orderId=101` always go to partition 2.
- Hash function is consistent across all producers.
- Benefits:
  - Maintains order for records with same key.
  - Useful for event sourcing or ordered event streams.

### Partitioning Without Key (Sticky Strategy - Modern Kafka)

- If producer sends message **without a key**:
  - Modern Kafka (3.0+) uses **sticky partitioning** by default.
  - Sticky strategy: batches of records are sent to same partition before switching.
  - After batch is full or `linger.ms` expires, producer switches to next partition.
  - This improves batching efficiency compared to round-robin.
- Older Kafka versions used round-robin (sent one message to each partition in order).
- Benefits of sticky:
  - Better compression.
  - Fewer requests to broker (larger batches).
  - Improved throughput.
- Records without key are load-balanced across partitions.

### Key vs No-Key Comparison Table

| Aspect | With Key | Without Key |
|--------|----------|-------------|
| **Partitioning Method** | Hash-based (deterministic) | Sticky (batching) |
| **Partition Assignment** | Same key → same partition | Batches are sticky, then rotate |
| **Ordering Guarantee** | Ordering preserved within key | No ordering guarantee |
| **Use Case** | Event sourcing, ordered streams | High-throughput, unordered |
| **Example** | `key="customer-123"` → partition 0 | No key → batches to partition 0, then 1, then 2 |

### Example with Key and Without Key

**With Key:**
```bash
./kafka-console-producer.sh --bootstrap-server localhost:9092 --topic orders
key=order-001	{"product":"laptop","amount":999}
key=order-001	{"product":"mouse","amount":25}
# Both messages go to same partition (e.g., partition 0) because same key
```

**Without Key:**
```bash
./kafka-console-producer.sh --bootstrap-server localhost:9092 --topic events
{"event":"user-login","timestamp":"10:00"}
{"event":"user-click","timestamp":"10:01"}
# Batches of messages go to partition 0 until batch full, then switch to partition 1
```

- Example:
  - all events for `orderId=101` can go to same partition.

## 15) Rebalancing

- Kafka automatically rebalances partitions when:
  - a new consumer joins a group,
  - a consumer dies,
  - partitions change.
- Rebalancing means Kafka redistributes partitions across consumers in the group.
- During rebalance, there can be a short pause in processing.
- Kafka does not send the same partition to multiple consumers inside the same group at the same time.

## 16) Can One Producer Send Same Data to 2 Consumers for Scaling?

- Inside the same consumer group:
  - one partition record is processed by one consumer instance only.
  - Kafka uses partition assignment for scaling.
- If you want two different applications to receive the same message:
  - use two different consumer groups.
- Example:
  - `payment-service` group reads the message.
  - `audit-service` group also reads the same message.
- Same group = load sharing.
- Different groups = fan-out to multiple applications.

## 17) Altering Partition Count and Replication Factor

- Partition count can be increased.
- Partition count cannot be reduced directly in normal Kafka operations.
- Increasing partitions may affect key distribution and ordering expectations for future messages.
- So it is better to plan partition count carefully in advance.
- Replication factor is not typically changed with simple topic alter command.
- Changing replication factor usually involves partition reassignment/admin operations.

## 18) Offset Tracking and Consumer Lag

- Kafka keeps track of committed offset per consumer group per partition.
- This helps consumer resume from last committed position after restart/failure.

```bash
./kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --describe \
  --group cg
```

- Important columns:
  - `CURRENT-OFFSET`
    - last committed offset by the consumer group.
  - `LOG-END-OFFSET`
    - latest offset available in Kafka for that partition.
  - `LAG`
    - difference between `LOG-END-OFFSET` and `CURRENT-OFFSET`.
- Lag shows how far behind consumer group is.

## 19) Resetting Offsets

- Offsets can be reset for testing or recovery scenarios.
- Example: shift backward by 3 records.

```bash
./kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --topic offset-tracking-topic \
  --group cg \
  --reset-offsets \
  --shift-by -3 \
  --execute
```

- `--shift-by 3` moves forward.
- `--shift-by -2` moves backward.
- Offset reset should be used carefully in production.

## 20) Bootstrap Server Meaning

- `bootstrap-server` means initial Kafka broker address used by client to connect.
- Client does not need all broker addresses there, just enough to connect initially.
- After connection, client fetches cluster metadata and learns about other brokers.

## 21) Short Interview Version

- Kafka = distributed append-only event log.
- Topic -> partitions -> offsets.
- Broker stores data; controller manages metadata.
- Ordering is guaranteed only within a partition.
- Replication provides fault tolerance.
- Consumer groups provide horizontal scaling.
- Same group = load sharing.
- Different groups = same message can be consumed by multiple applications.
- Producer key decides partition and preserves order for related records.

## kafka stream 
- client side library for building stream processing applications on top of Kafka.
- near real time processing of data streams.
- horizontally scalable, fault tolerant, stateful stream processing.
use case : taxi car app where multiple car share its location and we want to find nearest car to a user in real time.
- 

# Kafka vs RabbitMQ: When to Choose What

Both Kafka and RabbitMQ help decouple services and absorb traffic spikes, but they solve different messaging problems.

## Quick Decision Rule

- Choose **RabbitMQ** for task queues and request-driven background jobs.
- Choose **Kafka** for event streaming, replay, and multiple independent consumers.

## RabbitMQ

RabbitMQ follows the traditional message broker model:

1. A producer publishes a message to an exchange.
2. Routing rules send the message to the correct queue.
3. A consumer reads the message and sends an ACK.
4. After ACK, the broker removes the message from the queue.

### Best Fit

- Task queues and background processing
- Smart routing patterns
- Low latency at moderate scale

### Typical Examples

- Image resizing
- Sending emails
- Payment processing workflows
- Instagram-like upload pipelines

## Kafka

Kafka is a distributed event log. Messages are retained based on topic retention configuration, so multiple systems can read the same data independently.

### Key Traits

- Durable event history
- Replay capability
- High throughput at large scale
- Batch-based consumer reads
- Ordering is guaranteed **within a partition** (often used as per-entity ordering via key-based partitioning)

### Best Fit

- Multiple readers on the same event stream
- Event-driven architecture and analytics
- Audit/event history requirements

### Typical Example

- Netflix-style large-scale event streaming

## Important Ordering Note

- RabbitMQ can preserve queue order for a single queue/consumer flow.
- Kafka guarantees order only within a partition, not across all partitions of a topic.


# ADR-0115: Consumer configuration

## Status

Accepted

## Context

With its default configuration, a consumer without a stored position starts at the end of the topic, so it never sees the events published before it first ran. Spring Kafka does not continue the trace of a message by default either, although the outbox sends it ([ADR-0092](../debezium/0092-outbox-message-format.md)).

## Decision

- Each microservice consumes with a single consumer group, named after it (`spring.kafka.consumer.group-id: inventory-service`).
- A group without a stored position reads the topic from its start (`spring.kafka.consumer.auto-offset-reset: earliest`).
- Each message is processed in the trace of the change that caused it, read from its `traceparent` header (`spring.kafka.listener.observation-enabled: true`).
- These settings are written in `application.yaml`. The addresses of the brokers are not: each environment sets them (`SPRING_KAFKA_BOOTSTRAP_SERVERS` in the Compose environment).
- In the Compose environment, a microservice that consumes events waits until the topics are created (`kafka-topics-init`, [ADR-0087](0087-topic-declarations.md)).

## Consequences

- Every instance of a microservice shares the work, and each event is processed by one of them.
- A new consumer processes the events that the topic still keeps. Those older than its retention are lost for it.
- If the position of a group is lost, its events are read again, and the inbox discards those already processed ([ADR-0111](../../../architecture/0111-transactional-inbox.md)).
- A trace goes from the request that changed an aggregate to the changes it causes in other services, and to the events that these publish.

## Examples

### Good: The configuration of a consumer

```yaml
spring:
  kafka:
    consumer:
      group-id: inventory-service
      auto-offset-reset: earliest
    listener:
      observation-enabled: true
```

### Bad: The default position

```yaml
spring:
  kafka:
    consumer:
      group-id: inventory-service   # starts at the end: the products created before are never registered
```

## Real world examples

- [inventory-service/src/main/resources/application.yaml](../../../../../inventory-service/src/main/resources/application.yaml): the configuration of the consumer.
- [compose.yaml](../../../../../compose.yaml): the brokers of the environment, and the wait for the topics.

## Related ADRs

- [ADR-0087: Topic declarations](0087-topic-declarations.md)
- [ADR-0098: Telemetry export](../../observability/opentelemetry/0098-telemetry-export.md)
- [ADR-0111: Transactional inbox](../../../architecture/0111-transactional-inbox.md)

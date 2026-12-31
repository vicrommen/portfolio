# ADR-0117: Dead letter queues

## Status

Accepted

## Context

An event that a consumer cannot process has to be kept somewhere to be reviewed, without holding the ones behind it ([ADR-0116](0116-failed-events.md)). The same event can fail in one consumer and be processed by the others, so a queue shared by the consumers of a topic would not tell whose failure it holds.

## Decision

- Each consumer has a dead letter queue for each topic it reads: a topic named `<consumer>.<source topic>.dlq`, where the consumer is its consumer group (for example, `inventory-service.catalog-service.product.events.dlq`). Like any other topic, its name starts with the microservice it belongs to: the one that failed, not the one that published the event. A source topic that is already named after the consumer, such as that of its commands, only adds the suffix: `inventory-service.commands.dlq`.
- The name is built from the topic of the failed message, so a new listener needs no code for it.
- The consumer declares it in its own `kafka/topics/` folder, as its other topics ([ADR-0087](0087-topic-declarations.md)), with the partitions of the source topic and a retention of 30 days, longer than that of the source.
- The message is sent as it was received: its key, its value and its headers, including its `id` and its trace. The failure and the origin (topic, partition, offset) are added in the headers of Spring Kafka (`kafka_dlt-*`).
- Once the message is in the queue, it is logged at `ERROR` with the id of the message, its key, its origin, the name of the queue and the stack trace. The payload is not logged, since it may carry personal data.
- If the message cannot be sent to the queue, it is not consumed: it is processed again.

## Consequences

- The name tells which consumer failed and which topic it was reading.
- A message can be sent again without being applied twice: it keeps its id, and the inbox discards it if it was processed ([ADR-0111](../../../architecture/0111-transactional-inbox.md)).
- A new consumed topic needs the declaration of its queue: topics are not created automatically, so without it a failed event cannot leave its partition.
- A message that nobody reviews in 30 days is lost.

## Examples

### Good: The queues of a consumer

```text
inventory-service/kafka/topics/
    inventory-service.catalog-service.product.events.dlq.properties
    inventory-service.commands.dlq.properties
```

### Bad: A queue shared by every consumer of the topic

```text
catalog-service/kafka/topics/
    catalog-service.product.events.dlq.properties   # whose failure is it?
```

### Bad: Only the payload is kept

```java
kafkaTemplate.send(deadLetterQueue, message.value());   // without its id, it cannot be sent again safely
```

## Real world examples

- [inventory-service/kafka/topics/inventory-service.catalog-service.product.events.dlq.properties](../../../../../inventory-service/kafka/topics/inventory-service.catalog-service.product.events.dlq.properties): the declaration of a queue.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/EventErrorHandlerConfiguration.java](../../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/EventErrorHandlerConfiguration.java): its name, and the log of each message.

## Related ADRs

- [ADR-0086: Topic naming](0086-topic-naming.md)
- [ADR-0087: Topic declarations](0087-topic-declarations.md)
- [ADR-0092: Outbox message format](../debezium/0092-outbox-message-format.md)
- [ADR-0116: Failed events](0116-failed-events.md)

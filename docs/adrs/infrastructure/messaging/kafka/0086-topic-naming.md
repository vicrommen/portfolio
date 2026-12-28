# ADR-0086: Topic naming

## Status

Accepted

## Context

The name of a topic is what its consumers subscribe to. A name that does not say which microservice owns the topic leaves its consumers without someone to ask, and one topic per event type would split the events of an aggregate, which must keep their order.

## Decision

- The integration events of an aggregate are published to one topic, named `<microservice>.<aggregate>.events` in lowercase kebab-case (for example, `order-service.order.events`).
- The aggregate is the aggregate type of the outbox ([ADR-0082](../0082-integration-event-types.md)); the type of each event travels in a header, not in the name of the topic ([ADR-0092](../debezium/0092-outbox-message-format.md)).
- The dead letter queue of a consumer is named `<consumer>.<source topic>.dlq`, so its name also starts with the microservice it belongs to, the one that could not process the event ([ADR-0117](0117-dead-letter-queues.md)).
- Topics that belong to a tool keep the name the tool gives them, which tells them apart from the topics of events: the heartbeats of Debezium (`__debezium-heartbeat.<microservice>`, [ADR-0091](../debezium/0091-outbox-capture.md)) and the internal topics of Kafka Connect (`kafka-connect.<configs|offsets|status>`, [ADR-0088](0088-kafka-connect-cluster.md)).

## Consequences

- Consumers know from the name who owns a topic and which aggregate it carries.
- The events of an aggregate stay in one topic, ordered by its key.
- A consumer interested in one event type reads the whole topic and filters by its header.

## Examples

### Good: The microservice, the aggregate and what the topic carries

```text
order-service.order.events
```

### Good: The dead letter queue of a consumer

```text
inventory-service.catalog-service.product.events.dlq
```

### Bad: A topic per event type

```text
order-placed
order-cancelled   # the events of one order are no longer ordered
```

### Bad: A name without its owner, or with its mechanism

```text
order.events          # which microservice publishes it?
outbox.event.order    # the default of the outbox event router: exposes the outbox to consumers
```

## Real world examples

- [order-service/kafka/topics/order-service.order.events.properties](../../../../../order-service/kafka/topics/order-service.order.events.properties): a topic of events.
- [inventory-service/kafka/topics/inventory-service.catalog-service.product.events.dlq.properties](../../../../../inventory-service/kafka/topics/inventory-service.catalog-service.product.events.dlq.properties): a dead letter queue.
- [order-service/kafka/topics/__debezium-heartbeat.order-service.properties](../../../../../order-service/kafka/topics/__debezium-heartbeat.order-service.properties): a topic named by its tool.

## Related ADRs

- [ADR-0082: Integration event types](../0082-integration-event-types.md)
- [ADR-0087: Topic declarations](0087-topic-declarations.md)
- [ADR-0091: Outbox capture](../debezium/0091-outbox-capture.md)
- [ADR-0092: Outbox message format](../debezium/0092-outbox-message-format.md)
- [ADR-0117: Dead letter queues](0117-dead-letter-queues.md)

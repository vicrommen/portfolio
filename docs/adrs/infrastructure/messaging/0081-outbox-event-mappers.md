# ADR-0081: Outbox event mappers

## Status

Accepted

## Context

Domain events are never published as they are: infrastructure maps each one to an integration event with its own schema ([ADR-0060](../../architecture/0060-integration-events.md)), stored as a row of the outbox ([ADR-0080](../database/0080-outbox-table.md)). The publisher of the outbox is shared by every microservice, while the events and their schemas belong to each microservice, and the events of an aggregate share part of what they store (the aggregate type, the id of the aggregate, the moment it happened).

## Decision

- Each domain event has its own mapper, a Spring bean that implements `OutboxEventMapper<E>` (shared kernel, `outbox-events` feature): `eventType()` returns the class of the event it translates, and `toOutboxEvent(E)` returns the row of the outbox.
- The publisher chooses the mapper by the type of the event it publishes. It fails when it is created if two mappers declare the same event, and when it publishes an event that no mapper translates: both are programming errors (`IllegalStateException`).
- The mappers of an aggregate extend a base class, `<Aggregate>EventMapper<E extends <Aggregate>Event>`, whose `toOutboxEvent` is `final`: it fills the aggregate type, the id of the aggregate, the moment of the event and writes the payload as JSON. Each mapper only provides its type ([ADR-0082](0082-integration-event-types.md)) and its payload ([ADR-0083](0083-integration-event-payloads.md)). If every event of the aggregate has the same payload, the base class builds it, and each mapper only provides its type.
- Mappers live in the persistence adapter of their aggregate (`infrastructure/persistence/<technology>/`), named `<Event>OutboxEventMapper`, and are package-private.

## Consequences

- A new event needs only a new mapper, with its type and payload; nothing else changes.
- The parts that every event of an aggregate shares are written once.
- The compiler no longer checks that every event is translated, as a `switch` over the sealed event interface would: a test does it instead ([ADR-0084](../../testing/0084-published-event-tests.md)).

## Examples

### Good: A mapper that only provides its type and payload

```java
@Component
class OrderCancellationRequestedOutboxEventMapper extends OrderEventMapper<OrderCancellationRequested> {

    @Override
    public Class<OrderCancellationRequested> eventType() {
        return OrderCancellationRequested.class;
    }

    @Override
    protected String type() {
        return "order.cancellation-requested.v1";
    }

    @Override
    protected Object payload(OrderCancellationRequested requested) {
        ...
    }
}
```

### Bad: One mapper for every event of the aggregate

```java
class OrderOutboxEventMapper implements OutboxEventMapper<OrderEvent> {
    // one class that grows with every event, and repeats the common parts in every branch
}
```

### Bad: Each mapper fills the common parts on its own

```java
return new OutboxEventEntity("orders", event.orderId().value(), ...);   // another mapper writes "order"
```

## Real world examples

- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/OutboxEventMapper.java](../../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/OutboxEventMapper.java): the interface.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEventMapper.java): the base class of the mappers of an aggregate.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderConfirmedOutboxEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderConfirmedOutboxEventMapper.java): a mapper of an event without data of its own.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlEventPublisher.java](../../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlEventPublisher.java): the publisher, which chooses the mapper by the type of the event.

## Related ADRs

- [ADR-0060: Integration events](../../architecture/0060-integration-events.md)
- [ADR-0078: Transactional outbox](../../architecture/0078-transactional-outbox.md)
- [ADR-0080: Outbox table](../database/0080-outbox-table.md)
- [ADR-0082: Integration event types](0082-integration-event-types.md)
- [ADR-0083: Integration event payloads](0083-integration-event-payloads.md)
- [ADR-0084: Published event tests](../../testing/0084-published-event-tests.md)

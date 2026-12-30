# ADR-0078: Transactional outbox

## Status

Accepted

## Context

Other services react to the domain events of a microservice ([ADR-0030](0030-domain-events.md)), through integration events published to a message broker ([ADR-0060](0060-integration-events.md)). Writing to the database and to the broker are two separate operations: if the aggregate is stored and the publication fails, or the event is published and the transaction is rolled back, the other services and the microservice disagree, and nothing repairs it.

## Decision

- Domain events are published through a transactional outbox: the event is stored in a table of the database of the microservice, in the same transaction as the change of the aggregate that emitted it. A separate process (Debezium, reading the write-ahead log) publishes the stored events to the broker afterwards.
- The domain port is `EventPublisher` (shared kernel, `domain/aggregate/`), with `publishAll(List<DomainEvent>)`, which stores the events of an operation at once, and `publish(DomainEvent)`, which only calls it with a single event. Application services depend on it like on any other port ([ADR-0044](application/0044-transactional-application-services.md)).
- An application service publishes the event of the `Result` of the aggregate ([ADR-0029](0029-operation-results.md)) right after saving the aggregate, and only when the result changed: an unchanged result is neither saved nor published ([ADR-0031](0031-idempotent-operations.md)).
- The publisher never opens a transaction of its own (`@Transactional(propagation = MANDATORY)`): publishing outside the transaction of a use case fails instead of storing the event apart from the change.
- The bean of the port is `ObservedEventPublisher` (shared kernel, `outbox-events` feature, `infrastructure/outbox/`), a decorator of the adapter that stores the events. It publishes the events with the adapter and then notifies every `EventPublisherObserver` bean of each one, which reacts to the published events without knowing how they are stored (for example, to count them, [ADR-0080](../infrastructure/database/0080-outbox-table.md)). If the adapter rejects any event, none is notified. The decorator is the bean, so it is the one that requires the transaction.
- An observer never changes what is stored: work that must wait for the transaction, such as a metric, is done once it is committed.
- Rows of the outbox are never deleted, neither when they are stored nor once they are published. If Debezium loses its position in the write-ahead log, it reads the table again and publishes what it had not published yet, which it could not do with rows that were removed.
- How the outbox is stored is defined in [ADR-0080](../infrastructure/database/0080-outbox-table.md), and how each event is translated in [ADR-0081](../infrastructure/messaging/0081-outbox-event-mappers.md).

## Consequences

- The change of an aggregate and its event are committed or rolled back together.
- Events are published at least once: consumers must discard duplicates, by the id of the event.
- Events reach the broker with a delay, once the transaction is committed and the log is read.
- The outbox table grows with every change, without limit, and keeps the history of the events of the microservice.
- When Debezium reads the table again, it publishes every event once more: consumers discard them by the id of the event, as any other duplicate.
- What reacts to the published events (metrics, logs) is added as an observer, and keeps working if the adapter of the outbox is replaced.

## Examples

### Good: The event published after saving, only when the aggregate changed

```java
@Transactional
public Order change(UUID orderId, Long expectedVersion, ...) {
    Result<Order, OrderEvent> result = order.changeShippingAddress(Version.of(expectedVersion), address, clock);

    if (!result.changed()) {
        return result.value();
    }
    Order saved = orderRepository.save(result.value());
    result.event().ifPresent(eventPublisher::publish);
    return saved;
}
```

### Good: An observer of the published events

```java
class MicrometerPublishedEventCounter implements EventPublisherObserver {

    @Override
    public void published(DomainEvent event) {
        // counted once the transaction is committed
    }
}
```

### Bad: The adapter that stores the events also counts them

```java
class PostgreSqlEventPublisher implements EventPublisher {

    public void publish(DomainEvent event) {
        repository.save(toOutboxEvent(event));
        meterRegistry.counter("outbox.events").increment();   // lost if the outbox is stored somewhere else
    }
}
```

### Bad: The event sent to the broker from the use case

```java
Order saved = orderRepository.save(result.value());
kafkaTemplate.send("orders", event);   // sent even if the transaction is rolled back afterwards
```

### Bad: The event removed from the outbox once stored

```java
eventPublisher.publish(event);
outboxEventJpaRepository.deleteById(eventId);   // Debezium still reads the insert, but cannot publish it again
```

### Bad: An event published for an unchanged aggregate

```java
Order saved = orderRepository.save(result.value());
eventPublisher.publish(OrderPlaced.of(saved));   // the use case builds the event, and publishes it every time
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/EventPublisher.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/EventPublisher.java): the domain port.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java): a use case that always changes its aggregate.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/changeshippingaddress/ChangeShippingAddress.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/changeshippingaddress/ChangeShippingAddress.java): a use case that saves and publishes only when the aggregate changed.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlEventPublisher.java](../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlEventPublisher.java): the adapter that stores the events.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/ObservedEventPublisher.java](../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/ObservedEventPublisher.java): the decorator, which requires a transaction and notifies the observers.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/MicrometerPublishedEventCounter.java](../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/MicrometerPublishedEventCounter.java): an observer, which counts the events once their transaction is committed.

## Related ADRs

- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0030: Domain events](0030-domain-events.md)
- [ADR-0031: Idempotent operations](0031-idempotent-operations.md)
- [ADR-0044: Transactional application services](application/0044-transactional-application-services.md)
- [ADR-0060: Integration events](0060-integration-events.md)
- [ADR-0080: Outbox table](../infrastructure/database/0080-outbox-table.md)
- [ADR-0081: Outbox event mappers](../infrastructure/messaging/0081-outbox-event-mappers.md)
- [ADR-0084: Published event tests](../testing/0084-published-event-tests.md)
- [ADR-0091: Outbox capture](../infrastructure/messaging/debezium/0091-outbox-capture.md)

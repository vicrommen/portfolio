# ADR-0029: Operation results

## Status

Accepted

## Context

Aggregates are immutable ([ADR-0028](0028-immutable-aggregates.md)), so each operation has to hand back the new instance. The operation also produces a domain event that records the change, which the caller has to save together with the aggregate and publish.

A common approach is to keep the pending events in a list inside the aggregate, which the caller pulls and clears after saving it. That list is mutable state inside an immutable aggregate, and nothing reminds the caller to pull it. Another approach is to let the application layer build the events, which moves the knowledge of what changed out of the aggregate.

## Decision

- Every public operation of an aggregate, including the factory method that creates it, is a use case of the domain and returns `Result<T, E>` (shared kernel, [ADR-0017](0017-shared-kernel.md)): `value` is the resulting aggregate and `event` an `Optional` with the event that records the change.
- `E` is the event type of the aggregate (for example, `OrderEvent`), not a generic `DomainEvent`, so callers get the events of that aggregate only.
- An operation that changes the aggregate returns `Result.changed(value, event)`: every change emits exactly one event.
- An operation that changes nothing returns `Result.unchanged(this)`: the same instance and no event ([ADR-0031](0031-idempotent-operations.md)).
- The caller saves the aggregate and publishes the event only when `result.changed()` is `true`.
- `Result` does not carry errors: an operation that is not allowed throws a domain exception ([ADR-0026](0026-domain-exceptions.md)).
- Aggregates do not keep events in their state.

## Consequences

- The event is part of the return type, so a caller cannot use the new aggregate without seeing that there is an event to publish.
- The aggregate decides which event records each change, next to the code that makes it.
- Aggregates stay immutable, with no list of pending events to pull and clear.
- Callers know whether anything changed without comparing states, so they can skip saving and publishing.
- Each operation emits at most one event. An operation that needs several facts recorded has to put them in one event.
- Callers unwrap `value()` even when they do not need the event, which adds a step to every call.

## Examples

### Good: Operation that returns the new aggregate and its event

```java
public Result<Order, OrderEvent> confirm(Clock clock) {
    if (status == OrderStatus.CONFIRMED) {
        return Result.unchanged(this);
    }
    // ...
    Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).updatedAt(UpdatedAt.now(clock)));
    return Result.changed(confirmed, OrderConfirmed.of(confirmed));
}
```

### Bad: Events kept inside the aggregate

```java
public Order confirm(Clock clock) {
    Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED));
    confirmed.domainEvents.add(OrderConfirmed.of(confirmed));
    return confirmed;
}
```

### Bad: Events built outside the aggregate

```java
Order confirmed = order.confirm(clock);
eventPublisher.publish(new OrderConfirmed(confirmed.id(), Instant.now()));
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Result.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Result.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java)

## Related ADRs

- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0030: Domain events](0030-domain-events.md)
- [ADR-0031: Idempotent operations](0031-idempotent-operations.md)

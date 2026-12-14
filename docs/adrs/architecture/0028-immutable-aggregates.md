# ADR-0028: Immutable aggregates

## Status

Accepted

## Context

An aggregate is the consistency boundary of the domain model: its invariants must hold after every change. With mutable classes, every setter is a way to break them, a half-applied change can leave the aggregate invalid, and an instance shared between callers can change under them.

## Decision

- Every aggregate root is a `record` that implements `Aggregate<I>` (shared kernel, [ADR-0017](0017-shared-kernel.md)), where `I` is its identifier ([ADR-0018](0018-identifiers.md)). Its parts are value objects ([ADR-0016](0016-value-objects.md)).
- The canonical constructor validates every invariant, so an invalid aggregate cannot exist. It only rebuilds existing aggregates (for example, from persistence).
- New aggregates are created by a static factory method named after the business action (for example, `Order.place`), which generates the identifier and the initial state.
- Every change is a public method that returns a new instance and leaves the original untouched.
- Aggregates are equal by identity: `equals` and `hashCode` only use the id, whatever the state.
- Copies are built with generated withers ([ADR-0059](0059-generated-aggregate-copies.md)).

## Consequences

- Invariants are checked in one place, the canonical constructor, and hold for every instance.
- An aggregate can be shared and kept (for example, to compare the state before and after an operation) without defensive copies.
- Every change allocates a new instance and runs the whole validation again, which is negligible for aggregates of this size.

## Examples

### Good: Immutable record that changes through its operations

```java
@RecordBuilder
public record Order(OrderId id, CustomerId customerId, OrderStatus status, ...)
        implements Aggregate<OrderId>, OrderBuilder.With {

    public Order {
        requireNonNull(ValueUtils.of(ID, id));
        // ... every invariant
    }

    public static Result<Order, OrderEvent> place(CustomerId customerId, OrderLines lines, ...) {
        Order order = new Order(OrderId.generate(), customerId, OrderStatus.PENDING, ...);
        return Result.changed(order, OrderPlaced.of(order));
    }

    public Result<Order, OrderEvent> confirm(Clock clock) {
        // ...
        Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).updatedAt(UpdatedAt.now(clock)));
        return Result.changed(confirmed, OrderConfirmed.of(confirmed));
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Order order && id.equals(order.id));
    }
}
```

### Bad: Mutable aggregate with setters

```java
public class Order {

    private OrderStatus status;

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Aggregate.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Aggregate.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java)

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0018: Identifiers](0018-identifiers.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0059: Generated aggregate copies](0059-generated-aggregate-copies.md)

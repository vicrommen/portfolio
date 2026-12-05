# ADR-0030: Domain events

## Status

Accepted

## Context

Every change of an aggregate emits a domain event ([ADR-0029](0029-operation-results.md)), which other parts of the system react to (for example, a saga that reserves the stock of a placed order). Without a convention, events could be a single generic class with a type field and a map of data, could carry the whole aggregate or only an id, and could take their moment from the system clock instead of from the change.

Domain events also tend to be published as they are, which ties the messages other services consume to the internal model of the domain.

## Decision

- Each aggregate has a `sealed` event interface, named `<Aggregate>Event`, that extends `DomainEvent` (shared kernel, [ADR-0017](0017-shared-kernel.md)) and declares the identifier of the aggregate (for example, `OrderId orderId()`). It permits every event of the aggregate, so a `switch` over them is exhaustive.
- Each event is a `record` in the domain package of its aggregate, named in the past tense after the business fact (for example, `OrderPlaced`, `ShippingAddressChanged`, `OrderCancelled`).
- An event declares its own data, made of value objects:
  - The event that creates an aggregate carries the data that its consumers need, so they do not have to query the aggregate.
  - The other events carry the parts that changed, with their new values, and not the previous ones.
- `occurredAt` is the `updatedAt` of the aggregate after the change, so the event and the aggregate agree on when it happened.
- Each event has a package-private factory method, `static <Event> of(<Aggregate>)`, that the aggregate calls with its new state. The aggregate is the only one that creates its events.
- The canonical constructor of an event rejects missing data with `Objects.requireNonNull`, since only a programming error can cause it ([ADR-0026](0026-domain-exceptions.md)).
- Domain events are never published outside the microservice as they are: infrastructure maps them to integration events, with their own schema.

## Consequences

- Each event is typed and documents what happened and what data it carries.
- Adding an event to the sealed interface makes the compiler flag every `switch` that does not handle it.
- Events cannot be built with data that does not match the aggregate, since they are only created from it.
- Events without previous values are smaller, but a consumer that needs the old value has to keep it from earlier events.
- The internal model can change without breaking other services, at the cost of a mapping per event in infrastructure.

## Examples

### Good: Event of a change, built from the aggregate

```java
public sealed interface OrderEvent extends DomainEvent
        permits OrderPlaced, ShippingAddressChanged, OrderConfirmed, ... {

    OrderId orderId();
}

public record ShippingAddressChanged(OrderId orderId, Address shippingAddress, Instant occurredAt)
        implements OrderEvent {

    static ShippingAddressChanged of(Order order) {
        return new ShippingAddressChanged(order.id(), order.shippingAddress(), order.updatedAt().value());
    }
}
```

### Bad: Generic event with a type field and untyped data

```java
public record OrderEvent(String type, UUID orderId, Map<String, Object> data, Instant occurredAt) {
}

new OrderEvent("SHIPPING_ADDRESS_CHANGED", order.id().value(), Map.of("address", address), Instant.now());
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainEvent.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainEvent.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderEvent.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderEvent.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderPlaced.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderPlaced.java): event that creates an aggregate, with the data its consumers need.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/ShippingAddressChanged.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/ShippingAddressChanged.java): event of a change, with only the new value.

## Related ADRs

- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0029: Operation results](0029-operation-results.md)

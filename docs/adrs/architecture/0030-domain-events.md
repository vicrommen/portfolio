# ADR-0030: Domain events

## Status

Accepted

## Context

Every change of an aggregate emits a domain event ([ADR-0029](0029-operation-results.md)), which other parts of the system react to (for example, a saga that reserves the stock of a placed order). Without a convention, events could be a single generic class with a type field and a map of data, could carry the whole aggregate or only an id, and could take their moment from the system clock instead of from the change.

## Decision

- Each aggregate has a `sealed` event interface, named `<Aggregate>Event`, that extends `DomainEvent` (shared kernel, [ADR-0017](0017-shared-kernel.md)) and declares the identifier of the aggregate (for example, `OrderId orderId()`). It permits every event of the aggregate, so a `switch` over them is exhaustive.
- Each event is a `record` in the `event/` subpackage of the domain layer of its aggregate, together with the event interface ([ADR-0015](0015-package-by-domain-then-layer.md)), named in the past tense after the business fact (for example, `OrderPlaced`, `ShippingAddressChanged`, `OrderCancelled`).
- An event declares its own data, made of value objects:
  - The event that creates an aggregate carries the data that its consumers need, so they do not have to query the aggregate.
  - The other events carry the parts that changed, with their new values, and not the previous ones.
  - The event of a partial update ([ADR-0109](0109-partial-updates.md)) carries each part that can change as an `Optional`, empty when it did not change, even if it was given with the value it already had. A composite value object that changed is carried whole (for example, a price of which only the amount is new).
- `occurredAt` is the `updatedAt` of the aggregate after the change, so the event and the aggregate agree on when it happened.
- Each event has a factory method, `public static <Event> of(<Aggregate>)`, that the aggregate calls with its new state. The factory of the event of a partial update also receives the state before the change, `of(<Aggregate> before, <Aggregate> after)`, to tell which parts changed. The aggregate is the only one that creates its events. The factory is public because the event lives in another package than the aggregate, so the `domainEventsAreOnlyCreatedByTheirAggregate` rule of `AggregateArchRules` (shared kernel architecture fixtures, [ADR-0019](../testing/0019-architecture-tests.md)) enforces it: only the aggregate whose type is a parameter of a static factory of the event may call its factories or its constructor.
- The canonical constructor of an event rejects missing data with `Objects.requireNonNull`, since only a programming error can cause it ([ADR-0026](0026-domain-exceptions.md)).
- How domain events are published to other services is defined in [ADR-0060](0060-integration-events.md) and [ADR-0078](0078-transactional-outbox.md).

## Consequences

- Each event is typed and documents what happened and what data it carries.
- Adding an event to the sealed interface makes the compiler flag every `switch` that does not handle it.
- Events cannot be built with data that does not match the aggregate, since they are only created from it. The compiler cannot guarantee it across packages, so a violation is found by the architecture tests instead of at compile time.
- A consumer knows what changed without comparing, but one that needs the parts that did not change has to keep them from earlier events.
- Events without previous values are smaller, but a consumer that needs the old value has to keep it from earlier events.

## Examples

### Good: Event of a change, built from the aggregate

```java
public sealed interface OrderEvent extends DomainEvent
        permits OrderPlaced, ShippingAddressChanged, OrderConfirmed, ... {

    OrderId orderId();
}

public record ShippingAddressChanged(OrderId orderId, Address shippingAddress, Instant occurredAt)
        implements OrderEvent {

    public static ShippingAddressChanged of(Order order) {
        return new ShippingAddressChanged(order.id(), order.shippingAddress(), order.updatedAt().value());
    }
}
```

### Good: Event of a partial update, with only what changed

```java
public record ProductUpdated(ProductId productId, Optional<ProductName> name, Optional<Description> description,
        Optional<Price> price, Instant occurredAt) implements ProductEvent {

    public static ProductUpdated of(Product before, Product after) { ... }
}
```

### Bad: Generic event with a type field and untyped data

```java
public record OrderEvent(String type, UUID orderId, Map<String, Object> data, Instant occurredAt) {
}

new OrderEvent("SHIPPING_ADDRESS_CHANGED", order.id().value(), Map.of("address", address), Instant.now());
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/OrderEvent.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/OrderEvent.java): the sealed event interface of an aggregate, extending `DomainEvent`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/OrderPlaced.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/OrderPlaced.java): event that creates an aggregate, with the data its consumers need.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/ShippingAddressChanged.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/ShippingAddressChanged.java): event of a change, with only the new value.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/event/ProductUpdated.java](../../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/event/ProductUpdated.java): event of a partial update, with empty parts for what did not change.

## Related ADRs

- [ADR-0015: Package by domain, then by layer](0015-package-by-domain-then-layer.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0060: Integration events](0060-integration-events.md)
- [ADR-0078: Transactional outbox](0078-transactional-outbox.md)
- [ADR-0109: Partial updates](0109-partial-updates.md)

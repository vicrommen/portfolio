# ADR-0032: Time in the domain

## Status

Accepted

## Context

Several rules of the domain depend on the current moment: an aggregate records when it was created and last updated, and a moment rebuilt from persistence must not be in the future. If the domain reads the system time (`Instant.now()`), tests cannot know the expected values and have to compare moments with tolerances, and rules that depend on the current moment cannot be tested at a precise boundary.

The domain does not choose its own dependencies ([ADR-0014](0014-hexagonal-architecture.md)), and aggregates and value objects are immutable records and classes ([ADR-0016](0016-value-objects.md), [ADR-0028](0028-immutable-aggregates.md)) that are created all the time, so they cannot hold an injected clock.

## Decision

- The domain never reads the system time: it does not call `Instant.now()`, `LocalDateTime.now()`, `System.currentTimeMillis()` or `Clock.systemUTC()`, among others.
- Every method of the domain that needs the current moment receives a `java.time.Clock` as its last parameter (for example, `Order.place(..., clock)`, `CreatedAt.now(clock)`, `Instants.requireNotInFuture(value, clock)`).
- When several values of one operation must share the same moment, the operation reads the clock once and reuses the moment (for example, the creation and the last update of a newly placed order).
- Moments are `Instant` values, which have no time zone.
- Infrastructure provides the `Clock` as a bean, `Clock.systemUTC()`, from the `spring` feature of the shared kernel ([ADR-0057](0057-shared-spring-boot-configuration.md)), and the application layer passes it to the domain.
- Tests use a fixed clock (`InstantMother.fixedClock()`) and compare with its moment (`InstantMother.now()`), never with the system time.

## Consequences

- Tests are deterministic: they assert exact moments and can test rules at the boundary (for example, a moment one second after now).
- The clock that the application uses is chosen in one place, the infrastructure configuration.
- Every operation that touches time has an extra parameter, which makes its signature longer.
- Nothing stops new domain code from reading the system time except this rule and code review.

## Examples

### Good: Moment read from the given clock

```java
public static CreatedAt now(Clock clock) {
    return new CreatedAt(clock.instant());
}

public static Result<Order, OrderEvent> place(CustomerId customerId, OrderLines lines, Address shippingAddress,
        Clock clock) {
    CreatedAt createdAt = CreatedAt.now(clock);
    UpdatedAt updatedAt = UpdatedAt.of(createdAt.value(), clock);
    // ...
}
```

### Bad: Domain reading the system time

```java
public static CreatedAt now() {
    return new CreatedAt(Instant.now());
}
```

### Bad: Clock read several times for values that must share a moment

```java
CreatedAt createdAt = CreatedAt.now(clock);
UpdatedAt updatedAt = UpdatedAt.now(clock);
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/timestamp/CreatedAt.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/timestamp/CreatedAt.java): value object for the current moment and for existing moments, which are not in the future.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/time/Instants.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/time/Instants.java): validation that depends on the current moment.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java): operations that receive the clock, and `place`, which reads it once.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/time/ClockAutoConfiguration.java](../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/time/ClockAutoConfiguration.java): the system clock, provided as a bean to every microservice.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0040: Instant precision](0040-instant-precision.md)
- [ADR-0057: Shared Spring Boot configuration](0057-shared-spring-boot-configuration.md)

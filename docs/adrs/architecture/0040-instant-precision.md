# ADR-0040: Instant precision

## Status

Accepted

## Context

Java clocks can give moments with nanosecond precision (`Clock.systemUTC()` does on most systems), while PostgreSQL stores timestamps with microsecond precision. A moment saved and read back loses its last digits, so an aggregate loaded from the database differs from the one that was saved, and from the events emitted with it ([ADR-0030](0030-domain-events.md)). Truncating in the persistence mapper would hide the difference only in the database, while the aggregate in memory and its events would keep the nanoseconds.

## Decision

- Every moment in the domain has microsecond precision.
- Value objects that hold an `Instant` extend `InstantValue` (shared kernel, [ADR-0017](0017-shared-kernel.md)), a subclass of `Value<Instant>` whose `normalize()` truncates the moment to microseconds (`Instant.truncatedTo(ChronoUnit.MICROS)`).
- The truncation happens in the value object, not in the clock or the mapper, so it applies to every source of moments: the application clock, the fixed clocks of tests ([ADR-0032](0032-time-in-the-domain.md)) and the values rebuilt from persistence.

## Consequences

- An aggregate read back from the database has the same moments as the one that was saved, and as its events.
- Tests compare moments exactly, without tolerances.
- Sub-microsecond precision is lost, which no rule of the domain needs.
- A value object that holds an `Instant` without extending `InstantValue` keeps the nanoseconds; only code review prevents it.

## Examples

### Good: Moment value object that extends InstantValue

```java
@ValueObjectName("createdAt")
public final class CreatedAt extends InstantValue {

    private CreatedAt(Instant value) {
        super(value); // truncated to microseconds by InstantValue.normalize()
    }

    public static CreatedAt now(Clock clock) {
        return new CreatedAt(clock.instant());
    }
}
```

### Bad: Truncating in the persistence mapper

```java
entity.setCreatedAt(order.createdAt().value().truncatedTo(ChronoUnit.MICROS));
// the aggregate in memory and its events keep the nanoseconds
```

### Bad: Comparing moments with a tolerance in tests

```java
assertThat(loaded.createdAt().value()).isCloseTo(saved.createdAt().value(), within(1, ChronoUnit.MICROS));
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/time/InstantValue.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/time/InstantValue.java): base class that truncates moments to microseconds.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/timestamp/CreatedAt.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/timestamp/CreatedAt.java): a moment value object that adds its own rule (not in the future).

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0030: Domain events](0030-domain-events.md)
- [ADR-0032: Time in the domain](0032-time-in-the-domain.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)

# ADR-0055: Restoring persisted values

## Status

Accepted

## Context

Persistence rebuilds value objects from stored data. Some invariants only make sense when a value is created (for example, that a moment is not in the future), and a stored value stops meeting them as time passes. Rebuilding through the constructor would bypass every invariant; rebuilding through the creation factory would reject valid stored data.

## Decision

- A value object that is persisted has a factory that rebuilds it from its stored values (for example, `Total.of(amount, currency)` or `CreatedAt.restore(instant)`), so persistence never needs its constructor.
- That factory validates every invariant that still holds for a stored value, and skips those that only make sense when the value is created.

## Consequences

- Corrupt stored data is rejected when it is loaded, instead of entering the domain.
- A stored value is not rejected because time has passed.
- Value objects with creation-only invariants have two factories.

## Examples

### Good: A factory that rebuilds a stored moment

```java
public static CreatedAt of(Instant value, Clock clock) {   // created now: not in the future
    ...
}

public static CreatedAt restore(Instant value) {          // stored: valid when it was stored
    return ValueUtils.ofNullable(value, CreatedAt::new);
}
```

### Bad: Persistence rebuilds a stored moment with the creation factory

```java
CreatedAt.of(entity.getCreatedAt(), clock);   // rejects data stored with a clock ahead of this one
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/timestamp/CreatedAt.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/timestamp/CreatedAt.java): `of` for a new moment and `restore` for a stored one.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/line/Total.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/line/Total.java): a composite rebuilt from its stored amount and currency.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapper.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapper.java): persistence rebuilds every value through these factories.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0032: Time in the domain](0032-time-in-the-domain.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)

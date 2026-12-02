# ADR-0016: Value objects

## Status

Accepted

## Context

Aggregates built from primitive types (`String`, `UUID`, `BigDecimal`) spread validation and data-related logic across the code, allow invalid values to exist and make it easy to mix up arguments of the same type (for example, an order id and a customer id, both `UUID`).

## Decision

- Aggregates use value objects for their data instead of primitive types.
- A value object encapsulates the logic associated with its data and protects its invariants: it validates them on construction, so an invalid instance can never exist.
- Value objects are immutable and compared by value. In Java they are implemented as `record`s, with validation in the compact constructor. Identifiers are the exception: they extend the shared `Id` class ([ADR-0018](0018-identifiers.md)).
- Value objects live in the `domain` layer and do not depend on any framework.
- Invariant violations throw `IllegalArgumentException` with a message that explains the rule and the rejected value.
- Static factory methods with intention-revealing names (for example, `generate()` or `of(String)`) are provided when there is more than one way to create the value.

## Consequences

- Invalid data is rejected at the boundary of the domain, and the rest of the code can trust its values.
- Logic related to a piece of data lives in one place.
- Method signatures are type-safe and self-documenting.
- More small classes and mapping code at the infrastructure boundaries.

## Examples

### Good: Value object that protects its invariant

```java
public record Quantity(int value) {

    public Quantity {
        if (value <= 0) {
            throw new IllegalArgumentException("Quantity must be positive, but was " + value);
        }
    }
}

public OrderLine(ProductId productId, Quantity quantity) { ... }
```

### Bad: Primitives with validation scattered across the code

```java
public OrderLine(UUID productId, int quantity) { ... }

if (quantity <= 0) { throw ... }   // repeated in every caller
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderId.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderId.java)

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0018: Identifiers](0018-identifiers.md)

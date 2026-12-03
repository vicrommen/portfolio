# ADR-0016: Value objects

## Status

Accepted

## Context

Aggregates built from primitive types (`String`, `UUID`, `BigDecimal`) spread validation and data-related logic across the code, allow invalid values to exist and make it easy to mix up arguments of the same type (for example, an order id and a customer id, both `UUID`).

## Decision

- Every value with an invariant, however simple (for example, not blank or a maximum length), is a value object, both in aggregates and inside other value objects. Primitive types are only used for values without any invariant. This keeps each rule in a single place, reusable wherever the value appears, and makes values of different meaning impossible to swap (a `City` cannot be passed as a `Region`).
- A value object encapsulates the logic associated with its data and protects its invariants: it validates them on construction, so an invalid instance can never exist.
- Value objects are immutable and compared by value. In Java they are implemented as `record`s, with validation in the compact constructor. Identifiers are the exception: they extend the shared `Id` class ([ADR-0018](0018-identifiers.md)).
- Value objects live in the `domain` layer and do not depend on any framework.
- Invariant violations throw `IllegalArgumentException` with a message that explains the rule and the rejected value.
- Composite value objects are records made of other value objects. Each part protects its own invariants, and the composite only validates which parts are mandatory and the invariants that involve several parts. The knowledge behind a cross-part invariant belongs to the part that owns it, and the composite tells that part to validate it (*Tell, Don't Ask*): `Address` calls `country.validatePostalCode(postalCode)`, which throws with its own message, because the postal code format is a property of the country. The rule and its message are then the same for every value object or aggregate that combines those parts. A composite that inspects the internals of its parts, or asks them and throws its own error, is a sign that the rule is in the wrong place.
- Closed sets of values (for example, the countries orders are shipped to) are `enum`s, so values outside the set cannot be represented, and each constant can carry its own data and behaviour.
- Value objects normalize their input on construction (for example, trimming and upper-casing), so that equal values are equal objects.
- Value objects are not shared between microservices: each one models them for its own context. Only generic building blocks that must behave identically across the platform go to the shared kernel ([ADR-0017](0017-shared-kernel.md)), such as common validations (`Validations.requireNonNull(type, field, value)` for mandatory parts, `Text.require(type, value, size)` for text), so that the same rule produces the same message everywhere. Value objects and aggregates use them instead of writing their own checks for these rules. Text value objects declare a standard size ([ADR-0025](0025-text-sizes.md)).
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
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Address.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Address.java): composite value object made of `AddressLine`, `City`, `Region`, `PostalCode` and `ShippingCountry`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/ShippingCountry.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/ShippingCountry.java): closed set of values as an `enum`, which owns and validates the postal code format of each country.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/City.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/City.java): simple text value object using the shared `Text` validation.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/PostalCode.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/PostalCode.java): value object with normalization.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0018: Identifiers](0018-identifiers.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0025: Text sizes](0025-text-sizes.md)

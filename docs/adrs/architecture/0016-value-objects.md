# ADR-0016: Value objects

## Status

Accepted

## Context

Aggregates built from primitive types (`String`, `UUID`, `BigDecimal`) spread validation and data-related logic across the code, allow invalid values to exist and make it easy to mix up arguments of the same type (for example, an order id and a customer id, both `UUID`).

## Decision

- Every value with an invariant, however simple (for example, not blank or a maximum length), is a value object, both in aggregates and inside other value objects. Primitive types are only used for values without any invariant. This keeps each rule in a single place, reusable wherever the value appears, and makes values of different meaning impossible to swap (a `City` cannot be passed as a `Region`).
- A value object encapsulates the logic associated with its data and protects its invariants: it validates them on construction, so an invalid instance can never exist.
- Value objects are immutable `final` classes with a private constructor and static factory methods (for example, `of(...)` or `generate()`). Records are not used: a base class lets each value object validate itself and get its name, equality and text form from one place.
- Single-value value objects extend the shared `Value<T>` class, which holds the value and provides `value()`, `name()`, and final `equals`, `hashCode` (same concrete type and equal value) and `toString`. On construction, `Value` first calls `normalize(value)` (for example, trimming) and stores the result, and then calls `validate()`, which checks the stored value through `value()`. Both run before the subclass constructor, so they must only use constants. Text value objects extend `TextValue` ([ADR-0025](0025-text-sizes.md)) and identifiers extend `Id` ([ADR-0018](0018-identifiers.md)).
- Composite value objects (made of several value objects, for example `Address`) are also immutable `final` classes, with their own `equals`, `hashCode` and `toString`. A composite that is a generic building block can be an abstract base class in the shared kernel, extended by `final` classes that add their own rules: `Money` (amount and currency) is extended by `Price` and `Total`, and two amounts are equal only if they are of the same concrete type. Each part protects its own invariants, and the composite only validates which parts are mandatory and the invariants that involve several parts.
- The knowledge behind a cross-part invariant belongs to the part that owns it, and the composite tells that part to validate it (*Tell, Don't Ask*): `Address` calls `country.validatePostalCode(postalCode)`, which throws its own exception, because the postal code format is a property of the country. A composite that inspects the internals of its parts, or asks them and throws its own error, is a sign that the rule is in the wrong place.
- Factories of single-value value objects return `null` when their value is `null`, through `ValueUtils.ofNullable(value, factory)`, which holds the check in one place (for example, `City.of(null)` and `CreatedAt.restore(null)` return `null`). A value object validates its content, not its presence: whether a value is mandatory is decided by its holder (an aggregate or a composite value object), which rejects a missing part with the part's own name (for example, `city must not be null` in `Address`). So optional values need no checks when they are converted (`Region.of(region)`). Factories of composite value objects keep validating each part, because a partial value is an error.
- A value object that is persisted has a factory that rebuilds it from its stored values (for example, `Total.of(amount, currency)` or `CreatedAt.restore(instant)`), so persistence never needs its constructor. It validates every invariant that still holds for a stored value, and skips those that only make sense when the value is created (for example, that a moment is not in the future).
- Closed sets of values (for example, the countries orders are shipped to) are `enum`s, so values outside the set cannot be represented, and each constant can carry its own data and behaviour.
- Value objects live in the `domain` layer and do not depend on any framework.
- Value objects are not shared between microservices: each one models them for its own context. Only generic building blocks that must behave identically across the platform go to the shared kernel ([ADR-0017](0017-shared-kernel.md)): the base classes and the shared validations (`Validations`, `Text`, `Uuid`). Validations receive the value object itself and read its name and value from it ([ADR-0027](0027-public-names-in-error-messages.md)). Values that are not value objects (for example, the parts of a composite) are validated through `ValueUtils.of(name, value)`.
- Invariant violations throw a subclass of `InvalidValueException`, never `IllegalArgumentException` ([ADR-0026](0026-domain-exceptions.md)).

## Consequences

- Invalid data is rejected at the boundary of the domain, and the rest of the code can trust its values.
- Logic related to a piece of data lives in one place.
- Method signatures are type-safe and self-documenting.
- A value object only declares what is specific to it; validation, naming and equality come from its base class.
- More small classes and mapping code at the infrastructure boundaries.
- Composite value objects write their `equals`, `hashCode` and `toString` by hand.
- A value object created outside a holder (for example, a single value in a test or a query) can be `null`, so it is only safe to use once a holder has accepted it.

## Examples

### Good: Value object that gets its rules from its base class

```java
@ValueObjectName("city")
public final class City extends ShortText {

    private City(String value) {
        super(value);
    }

    public static City of(String value) {
        return ValueUtils.ofNullable(value, City::new);
    }
}

public Address(..., City city, ...) { ... }
```

### Good: The holder decides which parts are mandatory

```java
Address.of(AddressLine.of(line1), AddressLine.of(line2), City.of(city), Region.of(region), ...);

private Address(AddressLine line1, AddressLine line2, City city, Region region, ...) {
    this.city = requireNonNull(ValueUtils.of(CITY, city));   // mandatory, named by its holder
    this.region = region;                                     // optional
}
```

### Bad: Null checks repeated by every caller of an optional value

```java
Region regionValue = region == null ? null : Region.of(region);
```

### Bad: Primitives with validation scattered across the code

```java
public Address(..., String city, ...) { ... }

if (city == null || city.isBlank()) { throw ... }   // repeated in every caller
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/Address.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/Address.java): composite value object made of `AddressLine`, `City`, `Region`, `PostalCode` and `ShippingCountry`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/ShippingCountry.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/ShippingCountry.java): closed set of values as an `enum`, which owns and validates the postal code format of each country.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/PostalCode.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/PostalCode.java): text value object with its own normalization and format rule.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/line/Price.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/line/Price.java): composite that extends the shared abstract `Money` and adds its own rule (not negative).

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0018: Identifiers](0018-identifiers.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0025: Text sizes](0025-text-sizes.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0027: Public names in error messages](0027-public-names-in-error-messages.md)

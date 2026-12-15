# ADR-0054: Missing values

## Status

Accepted

## Context

A value object is created from input that may not have it (an optional region, a missing city in a request). If its factory rejects `null`, every caller checks for `null` before creating an optional value; if each value object decides whether it is mandatory, the same value object cannot be optional in one holder and mandatory in another, and the error names the value object instead of the part that is missing.

## Decision

- Factories of single-value value objects return `null` when their value is `null`, through `ValueUtils.ofNullable(value, factory)`, which holds the check in one place (for example, `City.of(null)` and `CreatedAt.restore(null)` return `null`).
- A value object validates its content, not its presence: whether a value is mandatory is decided by its holder (an aggregate or a composite value object), which rejects a missing part with the part's own name (for example, `city must not be null` in `Address`).
- Optional values need no checks when they are converted (`Region.of(region)`).
- Factories of composite value objects keep validating each part, because a partial value is an error.

## Consequences

- Optional values are converted without `null` checks in the callers.
- A missing part is reported with the name its holder gives it.
- A value object created outside a holder (for example, a single value in a test or a query) can be `null`, so it is only safe to use once a holder has accepted it.

## Examples

### Good: The holder decides which parts are mandatory

```java
Address.of(AddressLine1.of(line1), AddressLine2.of(line2), City.of(city), Region.of(region), ...);

private Address(AddressLine1 line1, AddressLine2 line2, City city, Region region, ...) {
    this.city = requireNonNull(ValueUtils.of(CITY, city));   // mandatory, named by its holder
    this.region = region;                                     // optional
}
```

### Bad: Null checks repeated by every caller of an optional value

```java
Region regionValue = region == null ? null : Region.of(region);
```

### Bad: A value object that decides it is mandatory

```java
public static Region of(String value) {
    Objects.requireNonNull(value, "region");   // cannot be optional in any holder
    return new Region(value);
}
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/ValueUtils.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/ValueUtils.java): `ofNullable`, the single place that turns a missing value into `null`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/City.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/City.java): a factory that returns `null` for `null`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/Address.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/Address.java): a holder that rejects its mandatory parts and keeps its optional ones.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0027: Public names in error messages](0027-public-names-in-error-messages.md)
- [ADR-0043: Application service input and output](application/0043-application-service-input-and-output.md)

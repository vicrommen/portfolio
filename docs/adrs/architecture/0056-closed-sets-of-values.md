# ADR-0056: Closed sets of values

## Status

Accepted

## Context

Some values can only take a few known values (the countries orders are shipped to, the statuses of an order). As text, any other value can be represented, and the data and rules of each value end up in `switch` statements spread across the code.

## Decision

- Closed sets of values are `enum`s, so values outside the set cannot be represented.
- Each constant carries its own data and behaviour (for example, each `ShippingCountry` validates its postal code format).

## Consequences

- Invalid values are impossible, and the compiler flags every `switch` that misses a constant.
- Adding a value to the set is a code change.

## Examples

### Good: Each constant carries its own rule

```java
public enum ShippingCountry {

    FRANCE("FR", "\\d{5}"),
    UNITED_STATES("US", "\\d{5}(-\\d{4})?");

    public void validatePostalCode(PostalCode postalCode) { ... }
}
```

### Bad: A closed set as text, with its rules elsewhere

```java
String country;
if (country.equals("FR") && !postalCode.matches("\\d{5}")) { throw ... }
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/ShippingCountry.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/ShippingCountry.java): constants that own and validate the postal code format of each country.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/status/OrderStatus.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/status/OrderStatus.java): the statuses of an order.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0027: Public names in error messages](0027-public-names-in-error-messages.md)
- [ADR-0054: Missing values](0054-missing-values.md)

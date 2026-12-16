# ADR-0065: Domain enums as application input

## Status

Accepted

## Context

Some input of a use case is a constant of a domain enum that is not a value object of its own (for example, the operator of a search filter). Received as text, the signature of the application service accepts any text, although only a few values are valid, and the compiler cannot help its callers. Received as a copy of the enum in the application layer, the same constants are declared twice and a mapper does nothing but convert one into the other.

## Decision

- Application services receive the constants of a domain enum that is not a value object of its own as the enum itself (for example, `FilterOperator`), an exception to the scalar input of [ADR-0043](0043-application-service-input-and-output.md).
- Converting text into the constant is the job of the adapter, like converting text into a `UUID` or a `Currency`: unknown text is a format error of its transport (for example, `400 request.invalid-format` in a REST API, [ADR-0046](../../infrastructure/api/rest/0046-api-error-responses.md)) and never reaches the application.
- Enums that are value objects of their own, with a public name and rules of their own (for example, `ShippingCountry`, [ADR-0056](../0056-closed-sets-of-values.md)), are not affected: they are received as their value, like any other value object, and the domain validates it.

## Consequences

- The signatures of application services only accept valid constants, and no enum is duplicated outside the domain.
- Adapters depend on those domain enums, and each transport rejects unknown text with its own format error, not with a code of the domain.
- The names of the constants are not part of the input of the use case: each adapter decides how its transport writes them (for example, in lowercase in a query string).

## Examples

### Good: The adapter converts the text, the service receives the enum

```java
FilterOperator operator = operatorOf(parameter);   // the adapter rejects unknown text as a format error
Page<Order> orders = searchOrders.search(Criteria.of(List.of(Filter.of(field, operator, values)), sorts, page, size));
```

### Bad: The service receives any text

```java
public record SearchFilter(String field, String operator, List<String> values) { }   // "LIKE" compiles
```

### Bad: A copy of the domain enum and a mapper

```java
public enum SearchOperator { EQ, NE, GT, ... }   // the constants of FilterOperator, declared again

FilterOperator toOperator(SearchOperator operator) {
    return FilterOperator.valueOf(operator.name());
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java): receives a search with its operators and directions as domain enums.

## Related ADRs

- [ADR-0043: Application service input and output](0043-application-service-input-and-output.md)
- [ADR-0039: Search criteria](../0039-search-criteria.md)
- [ADR-0046: API error responses](../../infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0056: Closed sets of values](../0056-closed-sets-of-values.md)

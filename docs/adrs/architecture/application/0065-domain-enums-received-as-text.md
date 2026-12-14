# ADR-0065: Domain enums received as text

## Status

Accepted

## Context

Some input of a use case is a constant of a domain enum that is not a value object of its own (for example, the operator of a search filter). If adapters convert it, they depend on the domain enum and each one rejects unknown text in its own way.

## Decision

- Constants of a domain enum that is not a value object of its own are received by application services as their exact name, as text ([ADR-0043](0043-application-service-input-and-output.md)).
- They are read with `Enums.of(name, type, text)` of the shared kernel: it returns `null` for `null` ([ADR-0054](../0054-missing-values.md)) and rejects any other unknown text with `value.unknown`, named after the value.

## Consequences

- The domain validates them like any other input, with its own code and public name.
- Adapters never depend on domain enums.
- The names of the constants become part of the input of the use case: renaming one changes it.

## Examples

### Good: The record reads the name with `Enums.of`

```java
public record SearchFilter(String field, String operator, List<String> values) {

    Filter toFilter() {
        return Filter.of(field, Enums.of(OPERATOR, FilterOperator.class, operator), values);
    }
}
```

### Bad: The adapter converts the text into the domain enum

```java
FilterOperator operator = FilterOperator.valueOf(request.operator());   // IllegalArgumentException, not a domain error
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Enums.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Enums.java): reads a constant from text, rejecting unknown text with `value.unknown`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchFilter.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchFilter.java): a record that receives an operator as text.

## Related ADRs

- [ADR-0043: Application service input and output](0043-application-service-input-and-output.md)
- [ADR-0026: Domain exceptions](../0026-domain-exceptions.md)
- [ADR-0054: Missing values](../0054-missing-values.md)

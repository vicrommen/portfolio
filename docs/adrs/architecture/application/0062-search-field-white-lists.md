# ADR-0062: Search field white lists

## Status

Accepted

## Context

Searches are described by `Criteria` ([ADR-0039](../0039-search-criteria.md)), whose filters and sorts name fields as raw text and carry their values as raw text. Running them as they arrive opens the door to injection and to searches on fields nobody meant to expose, and parsing their values in each adapter repeats code and gives other errors than the domain.

Which fields a caller may search is a security decision of the use case, not a detail of the database: two use cases may expose different fields of the same aggregate (for example, a search for administrators with more fields), and the protection must not depend on each read adapter remembering to check the search, nor change when the database does.

## Decision

- Each use case that searches declares the fields it accepts in a white list, a `SearchableFields`, in its own folder ([ADR-0042](0042-application-services.md)): a package-private class named after the use case, `<UseCase>WhiteList` (for example, `SearchOrdersWhiteList`), that holds it as a constant and returns it with `instance()`.
- Each field is declared with `SearchableField.filterable(name, parser, operators...)`, then `andSortable()` and `ignoringCase()` when they apply:
  - Its public name, as filters and sorts name it.
  - A `ValueParser` that reads the raw text as the type the value object of the field takes (`ValueParser.uuid`, `instant`, `integer`, `enumeration`) and then validates it with the value object (for example, `ValueParser.uuid(CustomerId::of)`), so invalid values fail with the codes of the domain. A text that cannot be read is named after the field (`value.invalid-uuid`, `value.invalid-instant`, `value.invalid-integer`, `value.unknown`); a value the value object rejects fails with the codes of the value object. Value objects do not parse text themselves.
  - An amount (`Money`) is two fields, its amount and its currency (for example, `priceAmount` and `priceCurrency`), read by `ValueParser.decimal()` and `ValueParser.currency()`. No value object validates them, since neither is a value object on its own. A text that cannot be read is named after the field (`value.invalid-decimal`, `value.invalid-currency`); a decimal with an exponent is rejected, so that a short text cannot stand for a huge number.
  - The operators it supports. A field is not sortable and compares text with case unless it is declared so.
- The application service checks the search before calling the read port: `criteria.validate(whiteList)` returns a `ValidatedCriteria`, with each filter as a `ValidatedFilter` whose values are already converted (a `UUID`, an `Instant`, the constant of an enum), and the sorts, page and size of the criteria. A filter of a client only becomes a `ValidatedFilter` through `validate`, and read ports receive a `ValidatedCriteria` ([ADR-0035](../0035-repositories.md)), so no adapter can run a search the white list has not accepted, and adapters translate it without checking it again.
- The application can narrow a search already validated with a filter of its own, which does not come from the client and is not in the white list (for example, the product whose movements are searched, or the status that every result must have): `validatedCriteria.add(filter)` returns a new `ValidatedCriteria` with the filter added after the others. The filter is created with `ValidatedFilter.of(field, operator, value)`, which takes a value object or a constant of an enum ([ADR-0056](../0056-closed-sets-of-values.md)), never a raw value, so its value is valid too, and rejects an operator that does not take a single value. A filter of a client is never added this way.
- A filter on a field that is not in the white list, or with an operator its field does not support, is rejected with an `InvalidValueException` (`criteria.filter.field-unknown`, `criteria.filter.operator-unsupported`). So is a sort on a field that is not in the white list or cannot be sorted by (`criteria.sort.field-unsupported`). The filters are checked first, in order, and then the sorts; the first rejection is thrown.
- Every rejection of a filter (its field, its operator or one of its values) is wrapped in an `InvalidFilterException` with the field and the operator of the filter, so that the caller can tell which filter was rejected, also when several filters share a field (`createdAt[gte]` and `createdAt[lt]`). It keeps the code, the name and the reason of the rejection it wraps. The white list throws it already wrapped, since it receives the whole filter, so no caller has to wrap it. The reasons of these rejections do not repeat the field or the operator: the wrapper tells them.
- `SearchableFields`, `SearchableField`, `ValueParser`, `ValidatedCriteria`, `ValidatedFilter` and the rejections live in the shared kernel, `domain.criteria` ([ADR-0017](../0017-shared-kernel.md)), next to `Criteria`. They have no framework dependency.

## Consequences

- The search surface of a use case is reviewed in a single file, its white list, and each use case exposes only the fields it needs.
- The protection is the same whatever the database: a read adapter cannot skip it, since its port only accepts a validated criteria, and it does not repeat it.
- Values are read and validated once, by the value objects of the domain, and adapters receive them already typed.
- Every filter must be met, so adding one never returns items that the validated search would not.
- Nothing checks the field of a filter added by the application, so a wrong name is only detected when the query runs.
- Use cases that search the same aggregate declare their white lists separately, even when they share fields.
- A field declared with an operator its values cannot support (for example, `CONTAINS` on instants) is only detected when an adapter translates it.

## Examples

### Good: White list in the folder of the use case, values validated by value objects

```java
final class SearchOrdersWhiteList {

    private static final SearchableFields INSTANCE = SearchableFields.of(
            SearchableField.filterable("customerId", ValueParser.uuid(CustomerId::of), EQ, IN),
            SearchableField.filterable("status", ValueParser.enumeration(OrderStatus.class), EQ, NE, IN, NIN),
            SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
                    BETWEEN).andSortable());

    static SearchableFields instance() {
        return INSTANCE;
    }
}
```

### Good: The use case validates the search before calling the read port

```java
@Transactional(readOnly = true)
public Page<Order> search(Criteria criteria) {
    return orderQueryRepository.search(criteria.validate(SearchOrdersWhiteList.instance()));
}
```

### Good: The application narrows a validated search with a value object

```java
criteria.add(ValidatedFilter.of("productId", FilterOperator.EQ, productId));   // productId is a ProductId
```

### Good: The application narrows a validated search with a constant of an enum

```java
criteria.validate(SearchAvailableProductsWhiteList.instance())   // the status is not in the white list
        .add(ValidatedFilter.of("status", FilterOperator.EQ, ProductStatus.AVAILABLE));
```

### Bad: A filter of the client added without the white list

```java
criteria.add(ValidatedFilter.of(filter.field(), filter.operator(), value));   // the client chooses the field
```

### Bad: The read port receives the search unchecked, and each adapter decides what it accepts

```java
public interface OrderQueryRepository {
    Page<Order> search(Criteria criteria);   // an adapter that forgets its white list runs any field
}
```

### Bad: Every caller of the white list wraps its rejections

```java
try {
    field = fields.requireFilterable(filter);
}
catch (InvalidValueException rejected) {
    throw new InvalidFilterException(filter.field(), filter.operator(), rejected);   // forgotten by the next caller
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrdersWhiteList.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrdersWhiteList.java): the white list of the order search, with its values validated by value objects.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/SearchableFields.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/SearchableFields.java): checks the filters and sorts, and wraps every rejection of a filter.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/ValidatedCriteria.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/ValidatedCriteria.java): the search accepted by a white list, which the application can only narrow.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/searchavailable/SearchAvailableProducts.java](../../../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/searchavailable/SearchAvailableProducts.java): a use case that narrows the validated search with a constant of an enum.

## Related ADRs

- [ADR-0039: Search criteria](../0039-search-criteria.md)
- [ADR-0042: Application services](0042-application-services.md)
- [ADR-0043: Application service input and output](0043-application-service-input-and-output.md)
- [ADR-0017: Shared kernel](../0017-shared-kernel.md)
- [ADR-0056: Closed sets of values](../0056-closed-sets-of-values.md)
- [ADR-0026: Domain exceptions](../0026-domain-exceptions.md)
- [ADR-0035: Repositories](../0035-repositories.md)
- [ADR-0038: Native queries](../../infrastructure/database/0038-native-queries.md)
- [ADR-0063: Stable search order](../../infrastructure/database/0063-stable-search-order.md)

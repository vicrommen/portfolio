# ADR-0062: Search field white lists

## Status

Accepted

## Context

Searches are described by `Criteria` ([ADR-0039](../../architecture/0039-search-criteria.md)), whose filters and sorts name fields as raw text. Building queries from those names opens the door to injection and to searches on fields nobody meant to expose, and parsing their values in each adapter repeats code and gives other errors than the domain.

## Decision

- The searchable fields of an aggregate are declared once, in a white list next to its adapter: `<Aggregate><Technology>FieldsWhiteList` (for example, `OrderPostgreSqlFieldsWhiteList`). For each field it declares:
  - Its public name and its path in the database.
  - The operators it supports, and whether it can be sorted by.
  - A `ValueParser` that reads the raw text as the type the value object of the field takes (`ValueParser.uuid`, `instant`, `enumeration`) and then validates it with the value object (for example, `ValueParser.uuid(CustomerId::of)`), so invalid values fail with the codes of the domain. A text that cannot be read is named after the field (`value.invalid-uuid`, `value.invalid-instant`, `value.unknown`); a value the value object rejects fails with the codes of the value object. Value objects do not parse text themselves.
  - Whether text is compared ignoring case.
- A filter on a field that is not in the white list, or with an operator its field does not support, is rejected with an `InvalidValueException` (`criteria.filter.field-unknown`, `criteria.filter.operator-unsupported`). So is a sort on a field that is not in the white list or cannot be sorted by (`criteria.sort.field-unsupported`). These exceptions live in `domain.criteria`, next to the other `criteria.*` exceptions, although the white list throws them.
- Every rejection of a filter (its field, its operator or one of its values) is wrapped in an `InvalidFilterException` with the field and the operator of the filter, so that the caller can tell which filter was rejected, also when several filters share a field (`createdAt[gte]` and `createdAt[lt]`). It keeps the code, the name and the reason of the rejection it wraps. The white list throws it already wrapped, since it receives the whole filter (`Fields.requireFilterable(filter)`, `Field.convert(filter)`), so no caller has to wrap it. The reasons of these rejections do not repeat the field or the operator: the wrapper tells them.
- The white list types (`Fields`, `Field`) and a generic translator, which turns a `Criteria` and a white list into a query with bound parameters, live in the shared kernel, `infrastructure/persistence/<technology>`: `hql` for HQL, the default ([ADR-0038](0038-native-queries.md)). They only produce text and parameters, so they add no third-party dependency.

## Consequences

- The search surface of an aggregate is reviewed in a single file, its white list.
- A rejected filter is identified by its field and operator, not only by the public name of the rejected part, so an adapter can name it as its caller wrote it.
- Field names and sort orders never reach the query unless they are in the white list.
- The shared kernel holds a generic translator that must be kept small and tested.

## Examples

### Good: White list next to the adapter, values validated by value objects

```java
final class OrderPostgreSqlFieldsWhiteList {

    private static final Fields INSTANCE = Fields.of(
            Field.filterable("customerId", "o.customerId", ValueParser.uuid(CustomerId::of), EQ, IN),
            Field.filterable("status", "o.status", ValueParser.enumeration(OrderStatus.class), EQ, NE, IN, NIN),
            Field.filterable("createdAt", "o.createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
                    BETWEEN).andSortable());

    static Fields instance() {
        return INSTANCE;
    }
}
```

### Good: The white list rejects a value in its filter

```java
public List<Object> convert(Filter filter) {
    try {
        return filter.values().stream().map(value -> parser.parse(name, value)).toList();
    }
    catch (InvalidValueException rejected) {
        throw new InvalidFilterException(filter.field(), filter.operator(), rejected);   // same code, name and reason
    }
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

### Bad: Field name taken from the request

```java
String hql = "select o from OrderEntity o where o." + filter.field() + " = :value";
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPostgreSqlFieldsWhiteList.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPostgreSqlFieldsWhiteList.java): the white list of the order, with its values validated by value objects.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlSearch.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlSearch.java): the generic translator to HQL with bound parameters.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/InvalidFilterException.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/InvalidFilterException.java): the rejection of a filter, with its field, its operator and the rejection it wraps.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/ValueParser.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/ValueParser.java): reads the raw text of a value and validates it with its value object.

## Related ADRs

- [ADR-0039: Search criteria](../../architecture/0039-search-criteria.md)
- [ADR-0063: Stable search order](0063-stable-search-order.md)
- [ADR-0017: Shared kernel](../../architecture/0017-shared-kernel.md)
- [ADR-0026: Domain exceptions](../../architecture/0026-domain-exceptions.md)
- [ADR-0038: Native queries](0038-native-queries.md)

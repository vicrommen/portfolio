# ADR-0039: Search criteria

## Status

Accepted

## Context

Aggregates have to be listed with filters, ordered and paginated. A query method for each combination of filters (`findByCustomerIdAndStatusOrderByCreatedAt...`) multiplies the methods of the read ports, and building queries from the field names a client sends opens the door to injection and to searches on fields nobody meant to expose. The read port lives in the domain ([ADR-0035](0035-repositories.md)), so it cannot use the paging types of Spring Data.

## Decision

- Searches are described by framework-free types in the shared kernel ([ADR-0017](0017-shared-kernel.md)), package `shared_kernel.domain.criteria`. They describe what is searched, not how:
  - `Criteria`: filters, sort, page and size.
  - `Filter`: field, operator and values, still as raw text.
  - `FilterOperator`: `EQ`, `NE`, `GT`, `GTE`, `LT`, `LTE`, `CONTAINS`, `IN`, `NIN` and `BETWEEN`, each with the number of values it takes.
  - `Sort`: field and direction (`ASC`, `DESC`).
  - `Page<T>`: items, page, size and total number of items.
- Every filter must be met (AND). Pages start at 0. The size is between 1 and 100, and `IN` and `NIN` take at most 100 values, so a single search cannot return or scan a whole table.
- A criteria with an invalid shape is rejected with subclasses of `InvalidValueException` ([ADR-0026](0026-domain-exceptions.md)). The rules of every value reuse the shared exceptions (for example, a missing or blank field is `value.blank`), named after the part (`criteria.filter.field`). Only the rules of the search have their own `criteria.*` codes: a negative page (`criteria.page.negative`), a size out of range (`criteria.size.out-of-range`) and a wrong number of values for an operator (`criteria.filter.values-count`).
- Each `<Aggregate>QueryRepository` exposes `Page<Aggregate> search(Criteria)` and documents in its Javadoc the fields and operators it supports.
- The searchable fields of an aggregate are declared once, in a white list next to its adapter: `<Aggregate><Technology>FieldsWhiteList` (for example, `OrderPostgreSqlFieldsWhiteList`). For each field it declares:
  - Its public name and its path in the database.
  - The operators it supports, and whether it can be sorted by.
  - A `ValueParser` that reads the raw text as the type the value object of the field takes (`ValueParser.uuid`, `instant`, `enumeration`) and then validates it with the value object (for example, `ValueParser.uuid(CustomerId::of)`), so invalid values fail with the codes of the domain. A text that cannot be read is named after the field (`value.invalid-uuid`, `value.invalid-instant`, `value.unknown`); a value the value object rejects fails with the codes of the value object. Value objects do not parse text themselves.
  - Whether text is compared ignoring case.
- A filter on a field that is not in the white list, or with an operator its field does not support, is rejected with an `InvalidValueException` (`criteria.filter.field-unknown`, `criteria.filter.operator-unsupported`). So is a sort on a field that is not in the white list or cannot be sorted by (`criteria.sort.field-unsupported`). These exceptions live in `domain.criteria`, next to the other `criteria.*` exceptions, although the white list throws them.
- The adapter always adds the id, ascending, as the last sort criterion, so that items with equal sort values keep the same order and pages do not repeat or skip items.
- The white list types (`Fields`, `Field`) and a generic translator, which turns a `Criteria` and a white list into a query with bound parameters, live in the shared kernel, `infrastructure/persistence/<technology>`: `hql` for HQL, the default ([ADR-0038](../infrastructure/database/0038-native-queries.md)). They only produce text and parameters, so they add no third-party dependency.
- The paging types of Spring Data (`Pageable`, `Page`) are not used.
- How a search is received through the REST API (query string syntax) is decided when the API exists.

## Consequences

- Every search of every aggregate has the same shape, limits and validation.
- The search surface of an aggregate is reviewed in a single file, its white list.
- Field names and sort orders never reach the query unless they are in the white list.
- The shared kernel holds a generic translator that must be kept small and tested.
- Each search runs two queries: the total and the page.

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

### Bad: A query method for each combination of filters

```java
public interface OrderQueryRepository {
    List<Order> findByCustomerIdAndStatusOrderByCreatedAtDesc(CustomerId customerId, OrderStatus status);
    List<Order> findByStatusAndCreatedAtAfter(OrderStatus status, Instant after);
}
```

### Bad: The read port depends on Spring Data

```java
public interface OrderQueryRepository {
    org.springframework.data.domain.Page<Order> search(Pageable pageable);
}
```

### Bad: Field name taken from the request

```java
String hql = "select o from OrderEntity o where o." + filter.field() + " = :value";
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/Criteria.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/Criteria.java): a search, with its filters, sorts and page limits.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlSearch.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlSearch.java): the generic translator to HQL with bound parameters.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPostgreSqlFieldsWhiteList.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPostgreSqlFieldsWhiteList.java): the white list of the order, with its values validated by value objects.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java): the adapter that runs the page and the total.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0035: Repositories](0035-repositories.md)
- [ADR-0038: Native queries](../infrastructure/database/0038-native-queries.md)

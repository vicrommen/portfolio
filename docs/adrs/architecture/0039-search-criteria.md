# ADR-0039: Search criteria

## Status

Accepted

## Context

Aggregates have to be listed with filters, ordered and paginated. A query method for each combination of filters (`findByCustomerIdAndStatusOrderByCreatedAt...`) multiplies the methods of the read ports. The read port lives in the domain ([ADR-0035](0035-repositories.md)), so it cannot use the paging types of Spring Data.

## Decision

- Searches are described by framework-free types in the shared kernel ([ADR-0017](0017-shared-kernel.md)), package `shared_kernel.domain.criteria`. They describe what is searched, not how:
  - `Criteria`: filters, sort, page and size.
  - `Filter`: field, operator and values, still as raw text.
  - `FilterOperator`: `EQ`, `NE`, `GT`, `GTE`, `LT`, `LTE`, `CONTAINS`, `IN`, `NIN` and `BETWEEN`, each with the number of values it takes.
  - `Sort`: field and direction (`ASC`, `DESC`).
  - `Page<T>`: items, page, size and total number of items.
  - `ValidatedCriteria` and `ValidatedFilter`: a criteria accepted by the white list of a use case, with its values converted ([ADR-0062](application/0062-search-field-white-lists.md)).
- Every filter must be met (AND). Pages start at 0. The size is between 1 and 100, and `IN` and `NIN` take at most 100 values, so a single search cannot return or scan a whole table.
- A criteria with an invalid shape is rejected with subclasses of `InvalidValueException` ([ADR-0026](0026-domain-exceptions.md)). The rules of every value reuse the shared exceptions (for example, a missing or blank field is `value.blank`), named after the part (`criteria.filter.field`). Only the rules of the search have their own `criteria.*` codes: a negative page (`criteria.page.negative`), a size out of range (`criteria.size.out-of-range`) and a wrong number of values for an operator (`criteria.filter.values-count`).
- A rejection of a filter, by its own rules or by the white list of the use case ([ADR-0062](application/0062-search-field-white-lists.md)), is an `InvalidFilterException`: it wraps the rejection, keeping its code, name and reason, and tells the field and the operator of the filter, so that callers can tell which filter was rejected (for example, `createdAt LT` among two filters on `createdAt`).
- Each `<Aggregate>QueryRepository` exposes `Page<Aggregate> search(ValidatedCriteria)` and documents in its Javadoc the names of the fields it can search.
- The fields a search may use are declared in a white list of the use case, which validates the criteria before calling the read port ([ADR-0062](application/0062-search-field-white-lists.md)). Adapters translate the validated criteria into a query (for HQL, [ADR-0077](../infrastructure/database/0077-hql-criteria-translators.md)), and the order of the results is made stable ([ADR-0063](../infrastructure/database/0063-stable-search-order.md)).
- The paging types of Spring Data (`Pageable`, `Page`) are not used.
- A REST API receives a search in its query string, with the syntax of [ADR-0071](../infrastructure/api/rest/0071-search-query-string-syntax.md).

## Consequences

- Every search of every aggregate has the same shape, limits and validation.
- Each search runs two queries: the total and the page.

## Examples

### Good: One search method that receives a validated criteria

```java
public interface OrderQueryRepository {
    Page<Order> search(ValidatedCriteria criteria);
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

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/Criteria.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/Criteria.java): a search, with its filters, sorts and page limits.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/Filter.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/Filter.java): rejects a wrong number of values in the filter.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java): the adapter that runs the page and the total.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0035: Repositories](0035-repositories.md)
- [ADR-0062: Search field white lists](application/0062-search-field-white-lists.md)
- [ADR-0063: Stable search order](../infrastructure/database/0063-stable-search-order.md)
- [ADR-0077: HQL criteria translators](../infrastructure/database/0077-hql-criteria-translators.md)
- [ADR-0071: Search query string syntax](../infrastructure/api/rest/0071-search-query-string-syntax.md)

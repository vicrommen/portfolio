# ADR-0035: Repositories

## Status

Accepted

## Context

Aggregates must be stored and loaded without the domain depending on the persistence technology ([ADR-0014](0014-hexagonal-architecture.md)). Writes and reads have different needs: writes go to the primary database and must detect concurrent changes, while reads may later go to read replicas or to separate read models (CQRS). A single repository for both makes it hard to split them later.

## Decision

- Each aggregate has two ports, declared in its `domain` package next to the aggregate:
  - `<Aggregate>Repository` (write side): only `save`. It receives the aggregate and returns it as stored, with its new version ([ADR-0036](0036-optimistic-locking.md)). It does not read.
  - `<Aggregate>QueryRepository` (read side): `findById(id)`, returning `Optional<Aggregate>`, and `search(Criteria)`, returning `Page<Aggregate>` ([ADR-0039](0039-search-criteria.md)). It returns aggregates rebuilt from persistence, without events. Projections or read models are added when a use case needs them.
- A use case that changes an aggregate loads it with the query repository, runs the operation and, only if the result is `changed` ([ADR-0029](0029-operation-results.md)), saves it with the write repository, going on with the aggregate that `save` returns.
- Adapters live in `infrastructure/persistence/<technology>/` and are named `<Technology><Aggregate>Repository` and `<Technology><Aggregate>QueryRepository` (for example, `PostgreSqlOrderRepository`).
- Framework repositories (for example, a Spring Data `<Aggregate>JpaRepository`) are a detail of the adapters: the application layer never uses them ([ADR-0041](../infrastructure/database/0041-spring-data-repositories.md)).
- Adapters are tested with integration tests against the real database, started with Testcontainers ([ADR-0013](../testing/0013-shared-containers-for-integration-tests.md)). In-memory databases (such as H2) and mocked databases are not used.

## Consequences

- The read side can move to a replica or to a read model without changing the write side.
- If the read side lags behind the primary database, a use case can load an outdated aggregate. Saving it then fails with a version conflict, never losing data, and the caller retries.
- Each aggregate has two interfaces and two adapters.
- Adapter tests need Docker and are slower than unit tests, but they test the real SQL, mapping and constraints.

## Examples

### Good: Write and read ports in the domain, next to the aggregate

```java
// order/domain
public interface OrderRepository {
    Order save(Order order);
}

public interface OrderQueryRepository {
    Optional<Order> findById(OrderId id);
    Page<Order> search(Criteria criteria);
}

// order/infrastructure/persistence/postgresql
class PostgreSqlOrderRepository implements OrderRepository {
    // uses OrderJpaRepository internally
}
```

### Bad: The domain port extends a framework repository

```java
// order/domain
public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
}
```

### Bad: A use case uses the framework repository

```java
class ConfirmOrderService {
    private final OrderJpaRepository orderJpaRepository;
}
```

### Bad: Saving without returning the stored aggregate

```java
public interface OrderRepository {
    void save(Order order); // the caller never gets the new version
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderRepository.java): write port, with the conflicts it reports.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderQueryRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderQueryRepository.java): read port.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java): write adapter, which implements the write port with Spring Data JPA.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java): read adapter, which implements the read port.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](0015-package-by-domain-then-layer.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0036: Optimistic locking](0036-optimistic-locking.md)
- [ADR-0039: Search criteria](0039-search-criteria.md)
- [ADR-0041: Spring Data repositories](../infrastructure/database/0041-spring-data-repositories.md)
- [ADR-0013: Shared containers for integration tests](../testing/0013-shared-containers-for-integration-tests.md)

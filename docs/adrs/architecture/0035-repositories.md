# ADR-0035: Repositories

## Status

Accepted

## Context

Aggregates must be stored and loaded without the domain depending on the persistence technology ([ADR-0014](0014-hexagonal-architecture.md)). Writes and reads have different needs: writes go to the primary database and must detect concurrent changes, while reads may later go to read replicas or to separate read models (CQRS). A single repository for both makes it hard to split them later.

## Decision

- Each aggregate has two ports, declared in its `domain` package next to the aggregate:
  - `<Aggregate>Repository` (write side): only `save`. It receives the aggregate and returns it as stored, with its new version ([ADR-0036](0036-optimistic-locking.md)). It does not read.
  - `<Aggregate>QueryRepository` (read side): `findById(id)`, returning `Optional<Aggregate>`, and `search(ValidatedCriteria)`, returning `Page<Aggregate>` ([ADR-0039](0039-search-criteria.md)): a search already accepted by the white list of the use case ([ADR-0062](application/0062-search-field-white-lists.md)). It returns aggregates rebuilt from persistence, without events. Projections or read models are added when a use case needs them.
- Adapters live in `infrastructure/persistence/<technology>/` and are named `<Technology><Aggregate>Repository` and `<Technology><Aggregate>QueryRepository` (for example, `PostgreSqlOrderRepository`).
- Framework repositories (for example, a Spring Data `<Aggregate>JpaRepository`) are a detail of the adapters ([ADR-0041](../infrastructure/database/0041-spring-data-repositories.md)).
- Adapters are tested as defined in [ADR-0061](../testing/0061-adapter-tests-against-real-infrastructure.md).

## Consequences

- The read side can move to a replica or to a read model without changing the write side.
- A read replica can lag behind the primary database. Use cases that change an aggregate load it in their read-write transaction ([ADR-0044](application/0044-transactional-application-services.md)), so they always read the primary database; only read-only use cases can read a replica.
- Each aggregate has two interfaces and two adapters.

## Examples

### Good: Write and read ports in the domain, next to the aggregate

```java
// order/domain
public interface OrderRepository {
    Order save(Order order);
}

public interface OrderQueryRepository {
    Optional<Order> findById(OrderId id);
    Page<Order> search(ValidatedCriteria criteria);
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
- [ADR-0062: Search field white lists](application/0062-search-field-white-lists.md)
- [ADR-0041: Spring Data repositories](../infrastructure/database/0041-spring-data-repositories.md)
- [ADR-0061: Adapter tests against real infrastructure](../testing/0061-adapter-tests-against-real-infrastructure.md)
- [ADR-0044: Transactional application services](application/0044-transactional-application-services.md)

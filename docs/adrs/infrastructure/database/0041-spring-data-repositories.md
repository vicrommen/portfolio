# ADR-0041: Spring Data repositories

## Status

Accepted

## Context

The persistence adapters implement the repository ports of the domain with Spring Data JPA ([ADR-0035](../../architecture/0035-repositories.md)). A Spring Data repository exposes generic operations (`save`, `delete`, `findAll`, ...) over persistence entities. If it can be reached from outside its adapter, any class can store or delete entities without the mapping, the validation of the aggregate on load ([ADR-0037](0037-persistence-mappers.md)) and the version handling ([ADR-0036](../../architecture/0036-optimistic-locking.md)) that the adapter guarantees.

## Decision

- Each aggregate has a Spring Data repository, `<Aggregate>JpaRepository`, that extends `JpaRepository<<Aggregate>Entity, <id type>>`.
- It lives in the package of the adapters that use it (`infrastructure/persistence/<technology>/`), next to the entity and the mapper, and it is package-private. Only the adapters of that package (write and read) and their integration tests, which are in the same package, use it.
- The adapters are package-private as well: outside the package, only the ports of the domain are visible, and Spring injects the adapter through them.
- An ArchUnit rule, `PersistenceArchRules` in the shared kernel's architecture fixtures ([ADR-0019](../../testing/0019-architecture-tests.md)), checks that every Spring Data repository is not public and lives in an `infrastructure.persistence` package. The rule allows an empty result, since a microservice may have no Spring Data repositories.

## Consequences

- The only way to store or load an aggregate is through its ports, so the mapping, the validation on load and the version handling cannot be bypassed.
- The compiler rejects any use of a Spring Data repository from another package, and the ArchUnit rule rejects making it public.
- Tests that need to read the stored data directly must be in the package of the adapter.

## Examples

### Good: Package-private Spring Data repository, used only by the adapter of its package

```java
// order/infrastructure/persistence/postgresql
interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {
}

@Repository
class PostgreSqlOrderRepository implements OrderRepository {

    private final OrderJpaRepository orderJpaRepository;
    // ...
}
```

### Bad: Public Spring Data repository used by a use case

```java
// order/infrastructure/persistence/postgresql
public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {
}

// order/application
class CancelOrderUseCase {

    private final OrderJpaRepository orderJpaRepository; // bypasses the ports, the mapper and the version
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderJpaRepository.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderJpaRepository.java): package-private Spring Data repository of the order.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java): package-private write adapter that uses it.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java): package-private read adapter that uses the same Spring Data repository.
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/PersistenceArchRules.java](../../../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/PersistenceArchRules.java): the rule that enforces it.

## Related ADRs

- [ADR-0035: Repositories](../../architecture/0035-repositories.md)
- [ADR-0036: Optimistic locking](../../architecture/0036-optimistic-locking.md)
- [ADR-0037: Persistence mappers](0037-persistence-mappers.md)
- [ADR-0019: Architecture tests](../../testing/0019-architecture-tests.md)

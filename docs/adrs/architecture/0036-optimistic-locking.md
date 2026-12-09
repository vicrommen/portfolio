# ADR-0036: Optimistic locking

## Status

Accepted

## Context

Two requests can load the same aggregate, change it and save it at the same time. Without any control, the last one to save overwrites the other one's change without noticing. Pessimistic locks avoid it, but they hold database locks while a request runs and do not work across requests (for example, a user who edits an order in a form). Clients will also need to tell which state of an aggregate they changed, so the version must reach the domain and, later, the API.

## Decision

- Every aggregate has a version: the `Version` value object of the shared kernel ([ADR-0017](0017-shared-kernel.md)), a non-negative `Long`, assigned by persistence when the aggregate is stored. An aggregate that has never been stored has no version (`null`).
- `Aggregate` declares `Version version()`, `null` until the aggregate is stored, implemented by a `version` component of the aggregate record ([ADR-0028](0028-immutable-aggregates.md)).
- The domain treats the version as opaque data: factory methods (for example, `Order.place`) create aggregates without a version, operations keep it unchanged, and only rebuilding an aggregate from persistence sets another one. The domain and the application layer never compare or increment versions.
- The write adapter checks the version atomically, in the same statement that writes ([ADR-0035](0035-repositories.md)):
  - An aggregate without a version is inserted. If an aggregate with the same id is already stored, it is a conflict.
  - Any other aggregate is updated only if the stored version is still its version. A different version, or no stored aggregate, is a conflict.
  - `save` returns the aggregate with its new version. The first stored version is the one the persistence technology assigns (0 with Hibernate).
  - With Spring Data JPA, the write adapter uses `saveAndFlush`, not `save`. Hibernate increments the version only when it flushes the changes, so after `save` the returned entity still has the previous version. Each transaction stores a single aggregate in a single row, so flushing early writes nothing that would not be written at commit.
- A conflict is not translated by the repositories: it fails with the exception of the persistence technology (for example, Spring's `OptimisticLockingFailureException`), and the error handler of the API translates it into a conflict response. The write port documents it without naming the technology. A duplicated primary key is also a conflict, but other integrity violations (for example, a `NOT NULL` column) are bugs and must not be translated into conflicts.
- The version will be exposed by the API, so that clients can tell which state they changed. How it is exposed is decided when the API exists.

## Consequences

- Concurrent writes to the same aggregate are detected: none of them silently overwrites another.
- No database locks are held while a request runs.
- A request that loses a conflict fails, and its caller has to reload the aggregate and retry.
- Every aggregate, its object mother and its assertions carry the version.

## Examples

### Good: The adapter relies on the version of the entity and lets conflicts through

```java
@Override
@Transactional
public Order save(Order order) {
    return OrderMapper.toDomain(orderJpaRepository.saveAndFlush(OrderMapper.toEntity(order)));
}
```

### Good: Operations keep the version

```java
Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).updatedAt(UpdatedAt.now(clock)));
```

### Bad: Comparing versions in the application layer

```java
Order stored = orderQueryRepository.findById(order.id()).orElseThrow();
if (!stored.version().equals(order.version())) {
    throw new IllegalStateException("Outdated order"); // not atomic: another write can happen in between
}
orderRepository.save(order);
```

### Bad: Changing the version in a domain operation

```java
Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).version(version.next()));
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Version.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Version.java): the version every aggregate carries.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java): `place` creates the order without a version and every operation keeps it.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java): write adapter that stores the order with `saveAndFlush` and returns it with its new version.

## Related ADRs

- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0035: Repositories](0035-repositories.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)

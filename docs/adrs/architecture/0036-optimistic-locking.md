# ADR-0036: Optimistic locking

## Status

Accepted

## Context

Two requests can load the same aggregate, change it and save it at the same time. Without any control, the last one to save overwrites the other one's change without noticing. Pessimistic locks avoid it, but they hold database locks while a request runs and do not work across requests (for example, a user who edits an order in a form). Clients will also need to tell which state of an aggregate they changed, so the version must reach the domain and, later, the API.

## Decision

- Every aggregate has a version: the `Version` value object of the shared kernel ([ADR-0017](0017-shared-kernel.md)), a non-negative `Long`. `Version.initial()` (0) means that the aggregate has never been stored.
- `Aggregate` declares `Version version()`, implemented by a `version` component of the aggregate record ([ADR-0028](0028-immutable-aggregates.md)).
- The domain treats the version as opaque data: factory methods (for example, `Order.place`) create the initial version, operations keep it unchanged, and only rebuilding an aggregate from persistence sets another one. The domain and the application layer never compare or increment versions.
- The write adapter checks the version atomically, in the same statement that writes ([ADR-0035](0035-repositories.md)):
  - An aggregate at the initial version is inserted. If an aggregate with the same id is already stored, it is a conflict.
  - Any other aggregate is updated only if the stored version is still its version. A different version, or no stored aggregate, is a conflict.
  - `save` returns the aggregate with its new version. The first stored version is 1.
- A conflict throws `VersionConflictException` (shared kernel), which extends `DomainException` with the code `aggregate.version-conflict` and carries the id of the aggregate ([ADR-0026](0026-domain-exceptions.md)). The adapter translates the exceptions of the persistence technology into it, and the write port documents it, so the application layer does not depend on the technology.
- The version will be exposed by the API, so that clients can tell which state they changed. How it is exposed is decided when the API exists.

## Consequences

- Concurrent writes to the same aggregate are detected: none of them silently overwrites another.
- No database locks are held while a request runs.
- A request that loses a conflict fails, and its caller has to reload the aggregate and retry.
- Every aggregate, its object mother and its assertions carry the version.

## Examples

### Good: The adapter checks the version and translates the conflict

```java
@Override
public Order save(Order order) {
    try {
        return OrderMapper.toDomain(orderJpaRepository.saveAndFlush(OrderMapper.toEntity(order)), clock);
    }
    catch (OptimisticLockingFailureException | DataIntegrityViolationException e) {
        throw new VersionConflictException(order.id());
    }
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
    throw new VersionConflictException(order.id()); // not atomic: another write can happen in between
}
orderRepository.save(order);
```

### Bad: Changing the version in a domain operation

```java
Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).version(version.next()));
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Version.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Version.java): the version every aggregate carries.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/VersionConflictException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/VersionConflictException.java): the conflict thrown by write repositories.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java): `place` creates the initial version and every operation keeps it.

## Related ADRs

- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0035: Repositories](0035-repositories.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)

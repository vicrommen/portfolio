# ADR-0036: Optimistic locking

## Status

Accepted

## Context

Two requests can load the same aggregate, change it and save it at the same time. Without any control, the last one to save overwrites the other one's change without noticing. Pessimistic locks avoid it, but they hold database locks while a request runs and do not work across requests (for example, a user who edits an order in a form). Clients will also need to tell which state of an aggregate they changed, so the version must reach the domain and, later, the API.

## Decision

- Every aggregate has a version: the `Version` value object of the shared kernel ([ADR-0017](0017-shared-kernel.md)), a non-negative `Long`, assigned by persistence when the aggregate is stored. An aggregate that has never been stored has no version (`null`).
- `Aggregate` declares `Version version()`, `null` until the aggregate is stored, implemented by a `version` component of the aggregate record ([ADR-0028](0028-immutable-aggregates.md)).
- The domain treats the version as opaque data: it never compares or increments it, and neither does the application layer.
  - Factory methods (for example, `Order.place`) create aggregates without a version.
  - Operations that a client requests on the state it read (for example, `Order.requestCancellation`) receive the version the client read (`expectedVersion`) and set it on the changed aggregate. So the write adapter checks it against the stored version, and a client that changes an aggregate based on an outdated read is rejected, even if the use case loaded the current version.
  - Any other operation (for example, those triggered by other services, which act on the version they load) keeps the version unchanged.
  - An operation that changes nothing ([ADR-0031](0031-idempotent-operations.md)) returns the aggregate unchanged, with its current version: it is not saved, so no version is checked, and a repeated request does not fail even if it is based on an outdated read.
  - Only rebuilding an aggregate from persistence sets the stored version.
- The write adapter checks the version atomically, in the same statement that writes ([ADR-0035](0035-repositories.md)):
  - An aggregate without a version is inserted.
  - Any other aggregate is updated only if the stored version is still its version. A different version, or no stored aggregate, is a conflict.
  - `save` returns the aggregate with its new version. The first stored version is the one the persistence technology assigns (0 with Hibernate).
  - With Spring Data JPA, the write adapter uses `saveAndFlush`, not `save`. Hibernate increments the version only when it flushes the changes, so after `save` the returned entity still has the previous version. Each transaction stores a single aggregate in a single row, so flushing early writes nothing that would not be written at commit.
- A conflict is not translated by the repositories: it fails with the exception of the persistence technology (for example, Spring's `OptimisticLockingFailureException`), and the error handler of the API translates it into a `412` ([ADR-0046](../infrastructure/api/rest/0046-api-error-responses.md)). The write port documents it without naming the technology.
- Neither the application service nor the persistence adapter retries a version conflict: they never reload the aggregate and repeat the operation. What happens next depends on who asked for the change:
  - A client: the conflict reaches it as a `412` ([ADR-0048](../infrastructure/api/rest/0048-etags-and-conditional-requests.md)), and it decides whether to read the resource again and retry, since only it knows whether its change still makes sense on the new state.
  - An event of another service: the error handler of the listener processes the event again, with the whole use case in a new transaction ([ADR-0116](../infrastructure/messaging/kafka/0116-failed-events.md)). The event is not based on the state of the aggregate, so its change is as valid on the new one.

## Consequences

- Concurrent writes to the same aggregate are detected: none of them silently overwrites another.
- No database locks are held while a request runs.
- A request that loses a conflict fails with a `412`, and its client decides whether to read the resource again and retry.
- An event that loses a conflict is applied later, on the new state, and keeps the change it conflicted with.
- Operations requested by clients carry one more parameter, the version the client read.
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

### Good: An operation requested by a client sets the version the client read

```java
public Result<Order, OrderEvent> requestCancellation(Version expectedVersion, CancellationReason reason, Clock clock) {
    ...
    Order requested = with(order -> order.version(expectedVersion).status(OrderStatus.CANCELLATION_REQUESTED)...);
```

### Bad: Incrementing the version in a domain operation

```java
Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).version(version.next()));
```

### Bad: A client operation that keeps the loaded version

```java
// The use case loaded version 5, but the client read version 4: saving with 5 overwrites
// the change made in between without noticing.
Order requested = with(order -> order.status(OrderStatus.CANCELLATION_REQUESTED).cancellationReason(reason));
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Version.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Version.java): the version every aggregate carries.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java): `place` creates the order without a version, `changeShippingAddress` and `requestCancellation` set the version the client read and the other operations keep it.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java): write adapter that stores the order with `saveAndFlush` and returns it with its new version.

## Related ADRs

- [ADR-0046: API error responses](../infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0048: ETags and conditional requests](../infrastructure/api/rest/0048-etags-and-conditional-requests.md)
- [ADR-0116: Failed events](../infrastructure/messaging/kafka/0116-failed-events.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0029: Operation results](0029-operation-results.md)
- [ADR-0035: Repositories](0035-repositories.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)

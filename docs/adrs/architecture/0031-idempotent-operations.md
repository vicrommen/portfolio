# ADR-0031: Idempotent operations

## Status

Accepted

## Context

Requests reach aggregates more than once: a client retries after a timeout, and messages between services (for example, the steps of a saga) are delivered at least once. If a repeated request changes the aggregate again, it emits a duplicate event and updates the aggregate for nothing. If it fails because the first request already moved the aggregate to another status, the caller sees an error for a request that actually succeeded.

## Decision

- Every operation of an aggregate is idempotent: applying it again with the same data leaves the aggregate as the first time.
- When the aggregate is already in the requested state, the operation returns `Result.unchanged(this)` ([ADR-0029](0029-operation-results.md)): the same instance, without an event and without updating it.
- The operation checks whether the aggregate is already in the requested state before checking whether its status allows the operation, so a repeated request does not fail after the aggregate moved on. For example, requesting the cancellation of an order with the same reason changes nothing, whether the cancellation is still requested or already completed.
- Requesting the same operation with different data, when the aggregate is already in the state that the operation leads to, is a conflict and throws a domain exception ([ADR-0026](0026-domain-exceptions.md)). For example, requesting the cancellation of an order again with another reason fails.
- The factory method that creates an aggregate is the exception: each call creates a new aggregate with a new identifier. Making creation idempotent requires an idempotency key provided by the caller, which is out of the scope of the domain.

## Consequences

- Retries and duplicate messages are safe: they neither emit duplicate events nor fail.
- Callers do not have to check the state of the aggregate before calling an operation.
- An unchanged result tells the caller that there is nothing to save or publish.
- Each operation needs an extra check, and its tests a case for the repeated request.
- A repeated request is accepted silently even when the aggregate reached that state through another way, since the aggregate does not remember which request changed it.
- Duplicate creation requests still create duplicate aggregates until idempotency keys exist.

## Examples

### Good: Repeated request checked before the status rule

```java
public Result<Order, OrderEvent> requestCancellation(CancellationReason reason, Clock clock) {
    if (CANCELLATION.contains(status) && reason.equals(cancellationReason)) {
        return Result.unchanged(this);
    }
    if (!CANCELLATION_REQUESTABLE.contains(status)) {
        throw OrderStatusNotAllowedException.toRequestCancellation(status);
    }
    // ...
}
```

### Bad: Status rule checked first, so a repeated request fails

```java
public Result<Order, OrderEvent> requestCancellation(CancellationReason reason, Clock clock) {
    if (!CANCELLATION_REQUESTABLE.contains(status)) {
        throw OrderStatusNotAllowedException.toRequestCancellation(status);
    }
    // ...
}
```

### Bad: Repeated request changes the aggregate again

```java
public Result<Order, OrderEvent> confirm(Clock clock) {
    Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).updatedAt(UpdatedAt.now(clock)));
    return Result.changed(confirmed, OrderConfirmed.of(confirmed));
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java): `changeShippingAddress` changes nothing with the same address in any status, and `requestCancellation` and `reject` fail with another reason.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderTest.java): a case for the repeated request of each operation, including that it keeps the current version.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java): stores the order only when the result changed.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/RequestOrderCancellationEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/RequestOrderCancellationEndToEndTest.java): a repeated request through the API answers the order unchanged, with its current ETag.

## Related ADRs

- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0028: Immutable aggregates](0028-immutable-aggregates.md)
- [ADR-0029: Operation results](0029-operation-results.md)

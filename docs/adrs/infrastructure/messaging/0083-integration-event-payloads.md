# ADR-0083: Integration event payloads

## Status

Accepted

## Context

The payload of an integration event is the schema its consumers read ([ADR-0060](../../architecture/0060-integration-events.md)). A payload that leaves out part of the domain event forces consumers to query the microservice, as [ADR-0030](../../architecture/0030-domain-events.md) wants to avoid, and parts written differently in each event (an amount as a number in one and as text in another, an address with other members) make consumers read each event in its own way.

## Decision

- The payload carries every member of its domain event, including `occurredAt`.
- Its members are named after the public names of the domain (for example, `orderId`, `cancellationReason`), in camelCase.
- It is built in the mapper of the event ([ADR-0081](0081-outbox-event-mappers.md)) as a `Map` of plain values, without a class per integration event: the contracts of its consumers check the members that they read ([ADR-0119](../../testing/0119-contract-tests.md)).
- Parts shared by several events are built by the same methods of the base mapper of the aggregate, so every event sends them in the same way:
  - An amount of money is `{ "amount": "<text>", "currency": "<ISO 4217 code>" }`, with the amount written as text in plain notation by the mapper, so the payload does not depend on how the JSON mapper writes decimals.
  - An address carries every one of its parts, with the country as its ISO 3166-1 alpha-2 code.
- An optional part that is missing is sent as `null`, never left out.
- Lists keep the order of the domain (for example, the lines of an order).

## Consequences

- Consumers find everything in the event and read the shared parts in one way.
- A payload is read only in its mapper, where every member is visible in one place.
- Without a class, the complete schema of each event is not documented apart from its mapper and its tests: a contract only has the members that its consumer reads.

## Examples

### Good: Every member of the event, with the shared parts built by the base mapper

```java
payload.put("orderId", placed.orderId().value());
payload.put("customerId", placed.customerId().value());
payload.put("lines", placed.lines().value().stream().map(OrderPlacedOutboxEventMapper::line).toList());
payload.put("total", money(placed.total()));
payload.put("shippingAddress", address(placed.shippingAddress()));
payload.put("occurredAt", placed.occurredAt());
```

### Bad: Only part of the event

```java
payload.put("orderId", placed.orderId().value());
payload.put("totalAmount", placed.total().amount());   // no lines, no address: consumers must query the order
```

### Bad: A missing optional part left out

```java
if (address.region() != null) {
    json.put("region", address.region().value());   // consumers cannot tell a missing member from a new one
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEventMapper.java): the shared parts, amounts and addresses.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPlacedOutboxEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPlacedOutboxEventMapper.java): a payload with lists and nested parts.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderRejectedOutboxEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderRejectedOutboxEventMapper.java): a flat payload.

## Related ADRs

- [ADR-0030: Domain events](../../architecture/0030-domain-events.md)
- [ADR-0060: Integration events](../../architecture/0060-integration-events.md)
- [ADR-0081: Outbox event mappers](0081-outbox-event-mappers.md)
- [ADR-0082: Integration event types](0082-integration-event-types.md)
- [ADR-0119: Contract tests](../../testing/0119-contract-tests.md)

# ADR-0060: Integration events

## Status

Accepted

## Context

Domain events ([ADR-0030](0030-domain-events.md)) are made of value objects and follow the internal model of the domain. Publishing them as they are to other services ties the messages those services consume to that model: any internal change breaks them.

## Decision

- Domain events are never published outside the microservice as they are.
- Infrastructure maps each domain event to an integration event, with its own schema, before publishing it: a mapper per event writes it as a row of the outbox ([ADR-0081](../infrastructure/messaging/0081-outbox-event-mappers.md)), with its type ([ADR-0082](../infrastructure/messaging/0082-integration-event-types.md)) and its payload ([ADR-0083](../infrastructure/messaging/0083-integration-event-payloads.md)).

## Consequences

- The internal model can change without breaking other services.
- Each published event needs a mapping in infrastructure.

## Examples

### Good: The domain event is mapped to its own schema before it is published

```java
@Override
protected Object payload(OrderRejected rejected) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("orderId", rejected.orderId().value());
    payload.put("rejectionReason", rejected.rejectionReason().value());
    payload.put("occurredAt", rejected.occurredAt());
    return payload;
}
```

### Bad: The domain event is written as it is

```java
jsonMapper.writeValueAsString(orderPlaced);   // its value objects become the schema that consumers read
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderRejectedOutboxEventMapper.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderRejectedOutboxEventMapper.java): a domain event mapped to its integration event.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEventMapper.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEventMapper.java): the parts shared by the integration events of an aggregate.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0030: Domain events](0030-domain-events.md)
- [ADR-0078: Transactional outbox](0078-transactional-outbox.md)
- [ADR-0081: Outbox event mappers](../infrastructure/messaging/0081-outbox-event-mappers.md)
- [ADR-0082: Integration event types](../infrastructure/messaging/0082-integration-event-types.md)
- [ADR-0083: Integration event payloads](../infrastructure/messaging/0083-integration-event-payloads.md)

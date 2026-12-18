# ADR-0082: Integration event types

## Status

Accepted

## Context

Each integration event carries a type, stored in the `type` column of the outbox ([ADR-0080](../database/0080-outbox-table.md)), that tells its consumers what it is and how to read its payload. Consumers depend on it: if it were the name of a Java class, renaming the class would change it, and if it had no version, a change of the payload that breaks them could not be told apart from the previous one.

## Decision

- The type is `<aggregate>.<event>.v<version>`: the aggregate and the event in lowercase, with the words of the event separated by hyphens, and the version of its payload (for example, `order.placed.v1`, `order.shipping-address-changed.v1`).
- It is a literal in the mapper of the event ([ADR-0081](0081-outbox-event-mappers.md)), never derived from the name of a class.
- The version starts at 1 and changes only when a change of the payload breaks its consumers: removing or renaming a member, or changing its type or meaning. Adding a member does not change it. A type that no consumer reads yet can still change without a new version.
- The aggregate type stored next to it is the same literal as the first part of the type (for example, `order`).

## Consequences

- Renaming the classes of the domain does not change what consumers receive.
- A consumer can tell, by the type alone, how to read the payload.
- A breaking change needs a new version, and consumers move to it on their own time.

## Examples

### Good: A literal with the aggregate, the event and the version

```java
@Override
protected String type() {
    return "order.shipping-address-changed.v1";
}
```

### Bad: The type taken from the class

```java
return event.getClass().getSimpleName();   // "ShippingAddressChanged": changes if the class is renamed
```

### Bad: A type without a version

```java
return "order.placed";   // a breaking change of the payload cannot be told apart
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPlacedOutboxEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderPlacedOutboxEventMapper.java): an event of one word.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/ShippingAddressChangedOutboxEventMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/ShippingAddressChangedOutboxEventMapper.java): an event of several words.

## Related ADRs

- [ADR-0081: Outbox event mappers](0081-outbox-event-mappers.md)
- [ADR-0083: Integration event payloads](0083-integration-event-payloads.md)

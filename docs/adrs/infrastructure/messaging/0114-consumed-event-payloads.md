# ADR-0114: Consumed event payloads

## Status

Accepted

## Context

A consumer has to read the payload that another service publishes ([ADR-0083](0083-integration-event-payloads.md)). Sharing its class between both services, for example in the shared kernel, would make them change and be deployed together, and would hide which members each consumer really needs.

## Decision

- Each consumer declares its own `record` for each version of an event that it processes, named `<Event>Payload`, package-private and next to its processor ([ADR-0113](0113-event-processors.md)). It is never shared with the producer or with other consumers.
- It declares only the members that this service uses, with the names of the published payload. The other members are ignored.
- Its members are plain Java types (`UUID`, `String`, ...), never value objects.
- It validates nothing: a missing member is `null`, and the domain rejects it ([ADR-0043](../../architecture/application/0043-application-service-input-and-output.md)).
- A member whose `null` has a meaning in the event (for example, a part that did not change) keeps its plain type, and the record offers a method that returns it as an `Optional`, named after that meaning (for example, `newName()`).

## Consequences

- A producer can add members, or change those that nobody reads, without affecting its consumers.
- The record tells which part of the event this service depends on.
- A member renamed by the producer without a new version is read as `null`, without any error. The compiler cannot detect it, so each record needs a contract that the producer verifies ([ADR-0119](../../testing/0119-contract-tests.md)).

## Examples

### Good: Only what this service reads

```java
/** The product and its new name, which is null if it did not change. */
record ProductUpdatedPayload(UUID productId, String name) {

    Optional<String> newName() {
        return Optional.ofNullable(name);
    }
}
```

### Bad: The payload of the producer, shared

```java
import com.vromero.portfolio.shared_kernel.events.ProductUpdated;   // both services change together
```

### Bad: Members that this service does not use

```java
record ProductCreatedPayload(UUID productId, String name, String description, Price price) {
}   // a change of the price would affect a service that does not read it
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayload.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayload.java): the members this service reads.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productupdated/v1/ProductUpdatedPayload.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productupdated/v1/ProductUpdatedPayload.java): a member that is `null` when it did not change.

## Related ADRs

- [ADR-0082: Integration event types](0082-integration-event-types.md)
- [ADR-0083: Integration event payloads](0083-integration-event-payloads.md)
- [ADR-0113: Event processors](0113-event-processors.md)
- [ADR-0119: Contract tests](../../testing/0119-contract-tests.md)

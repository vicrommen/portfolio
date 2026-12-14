# ADR-0060: Integration events

## Status

Accepted

## Context

Domain events ([ADR-0030](0030-domain-events.md)) are made of value objects and follow the internal model of the domain. Publishing them as they are to other services ties the messages those services consume to that model: any internal change breaks them.

## Decision

- Domain events are never published outside the microservice as they are.
- Infrastructure maps each domain event to an integration event, with its own schema, before publishing it.

## Consequences

- The internal model can change without breaking other services.
- Each published event needs a mapping in infrastructure.

## Examples

### Good: The domain event is mapped before it is published

```java
publisher.publish(OrderPlacedMessage.of(orderPlaced));
```

### Bad: The domain event is published as it is

```java
publisher.publish(orderPlaced);
```

## Real world examples

None yet.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0030: Domain events](0030-domain-events.md)

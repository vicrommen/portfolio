# ADR-0015: Package by domain, then by layer

## Status

Accepted

## Context

A microservice's source tree can be organized by technical layer first (`domain/`, `application/`, `infrastructure/` at the top) or by business domain first. Organizing by layer first scatters the code of a single business concept across distinct top-level folders and hides what the microservice is about.

## Decision

- The first level of folders under a microservice's base package expresses the business domains, not the code structure (for example, `order/`).
- Inside each domain folder, the second level contains the hexagonal architecture layers defined in [ADR-0014](0014-hexagonal-architecture.md): `domain/`, `application/` and `infrastructure/`.
- The application entry point (for example, `OrderServiceApplication`) stays in the base package, so that component scanning covers every domain.
- Each layer package has a `package-info.java` describing its responsibility.

## Consequences

- The top-level folders show what the microservice does at a glance.
- All the code of a domain lives together, which makes it easy to find, change or extract into another microservice.
- Each domain repeats the same three layer folders.

## Examples

### Good: Domain first, layers inside

```text
com/vromero/portfolio/order_service/
    OrderServiceApplication.java
    order/
        domain/
        application/
        infrastructure/
```

### Bad: Layers first, domains scattered

```text
com/vromero/portfolio/order_service/
    domain/
        order/
    application/
        order/
    infrastructure/
        order/
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order)

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)

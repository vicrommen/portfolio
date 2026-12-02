# ADR-0007: Database per microservice

## Status

Accepted

## Context

Several microservices need persistence. Sharing one database server between them is simpler to run, but it couples the services: a failure, overload or maintenance of that server affects all of them at once, making it a single point of failure, and services can end up depending on each other's tables.

## Decision

- Each microservice that needs persistence owns its own database instance. No database instance is shared between microservices.
- A microservice never reads or writes another microservice's database; data from other services is obtained through their APIs or events.
- In the development environment, each database runs as its own Compose service named `<microservice>-db` (for example, `order-service-db`).
- Database names and users are named after the microservice in snake_case (for example, `order_service`).

## Consequences

- A database failure only affects the microservice that owns it.
- Each microservice can evolve its schema, and even its database technology, independently.
- More database instances must be run and operated.
- Queries that span several services cannot be solved with joins and need API composition or events.

## Examples

### Good: One database service per microservice

```yaml
services:
  order-service-db:
    image: 'postgres:18'
    environment:
      - 'POSTGRES_DB=order_service'
  payment-service-db:
    image: 'postgres:18'
    environment:
      - 'POSTGRES_DB=payment_service'
```

### Bad: One shared database server for all microservices

```yaml
services:
  postgres:
    image: 'postgres:18'
    # order-service and payment-service both connect here
```

## Real world examples

- [compose.yaml](../../../compose.yaml)

## Related ADRs

- [ADR-0009: Root Compose development environment](../infrastructure/docker/0009-root-compose-development-environment.md)

# ADR-0066: Database naming

## Status

Accepted

## Context

Each microservice owns its database ([ADR-0007](../../architecture/0007-database-per-microservice.md)). Without a naming rule, the Compose services, databases and users of the microservices are named differently, and it is not obvious which database belongs to which microservice.

## Decision

- In the development environment, the database of a microservice runs as its own Compose service named `<microservice>-db` (for example, `order-service-db`).
- Databases and their users are named after the microservice in snake_case (for example, `order_service`).

## Consequences

- The owner of every database is read from its name.
- Connection URLs follow one pattern: `jdbc:postgresql://order-service-db:5432/order_service`.

## Examples

### Good: Named after the microservice

```yaml
services:
  order-service-db:
    environment:
      - 'POSTGRES_DB=order_service'
```

### Bad: Generic names

```yaml
services:
  db:
    environment:
      - 'POSTGRES_DB=app'
```

## Real world examples

- [compose.yaml](../../../../compose.yaml): the database service of the order service.
- [.env.example](../../../../.env.example): its user.

## Related ADRs

- [ADR-0007: Database per microservice](../../architecture/0007-database-per-microservice.md)
- [ADR-0009: Root Compose development environment](../docker/0009-root-compose-development-environment.md)
- [ADR-0011: Credentials in environment files](../docker/0011-credentials-in-environment-files.md)

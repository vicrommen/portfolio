# ADR-0009: Root Compose development environment

## Status

Accepted

## Context

The portfolio contains several microservices and their infrastructure. Evaluators and developers need a single command to run the whole system locally, without knowing how each microservice is built or configured.

## Decision

- A single `compose.yaml` in the repository root defines the development environment for all microservices.
- Each microservice is a Compose service built from its own `Dockerfile` (`build.context: .` and `build.dockerfile: <microservice>/Dockerfile`) and tagged `<microservice>:local`.
- Each microservice's infrastructure (for example, its database) is a separate Compose service, following [ADR-0007](../../architecture/0007-database-per-microservice.md).
- Infrastructure services declare a healthcheck, and microservices wait for them with `depends_on` and `condition: service_healthy`.
- Microservices receive their configuration through environment variables (for example, `SPRING_DATASOURCE_URL`), using Compose service names as hosts.
- Microservices do not include their own Compose files or the Spring Boot Docker Compose integration.

## Consequences

- The whole system starts with `docker compose up -d --build` from the repository root.
- Microservices start only when their dependencies are ready, avoiding startup failures.
- Every microservice runs from the same image that would be deployed.
- Rebuilding images is slower than running from the IDE, so day-to-day development of one microservice uses [ADR-0012](../0012-local-development-with-testcontainers.md).

## Examples

### Good: Microservice waits for its healthy database

```yaml
services:
  order-service-db:
    image: 'postgres:18'
    healthcheck:
      test: ['CMD-SHELL', 'pg_isready -U $$POSTGRES_USER -d $$POSTGRES_DB']

  order-service:
    build:
      context: .
      dockerfile: order-service/Dockerfile
    environment:
      - 'SPRING_DATASOURCE_URL=jdbc:postgresql://order-service-db:5432/order_service'
    depends_on:
      order-service-db:
        condition: service_healthy
```

### Bad: Compose file inside a microservice and no readiness check

```text
order-service/compose.yaml
payment-service/compose.yaml
```

```yaml
    depends_on:
      - order-service-db
```

## Real world examples

- [compose.yaml](../../../../compose.yaml)

## Related ADRs

- [ADR-0007: Database per microservice](../../architecture/0007-database-per-microservice.md)
- [ADR-0008: Multi-stage Docker images](0008-multi-stage-docker-images.md)
- [ADR-0010: Pinned container image versions](0010-pinned-container-image-versions.md)
- [ADR-0011: Credentials in environment files](0011-credentials-in-environment-files.md)

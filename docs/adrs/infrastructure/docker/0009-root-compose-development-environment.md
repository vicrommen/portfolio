# ADR-0009: Root Compose development environment

## Status

Accepted

## Context

The portfolio contains several microservices and their infrastructure. Evaluators and developers need a single command to run the whole system locally, without knowing how each microservice is built or configured.

## Decision

- A single `compose.yaml` in the repository root defines the development environment for all microservices.
- Each microservice is a Compose service built from its own `Dockerfile` (`build.context: .` and `build.dockerfile: <microservice>/Dockerfile`) and tagged `<microservice>:local`.
- Each microservice's infrastructure (for example, its database) is a separate Compose service, following [ADR-0007](../../architecture/0007-database-per-microservice.md).
- Infrastructure services and microservices declare a healthcheck, and the services that need them wait with `depends_on` and `condition: service_healthy`. When an image has no HTTP client, the healthcheck requests its endpoint with bash (`/dev/tcp`), run with `bash -c` if `sh` is not bash.
- Exception: an image without a shell (built `FROM scratch`, such as the OpenTelemetry Collector) cannot run a healthcheck, so it declares none, and the services that need it wait with `condition: service_started`. A comment in `compose.yaml` explains why. The services must not fail when it is not ready yet: for example, telemetry is exported again on the next attempt.
- Configuration that infrastructure keeps as code in the repository (for example, Kafka topics or Kafka Connect connectors) is applied by a one-shot service named `<infrastructure>-init`: it runs an idempotent script from the repository on every `docker compose up`, mounted read-only, and exits. The services that need that configuration wait with `condition: service_completed_successfully`. The script and the service are for development only: production applies its own configuration.
- Microservices receive their configuration through environment variables (for example, `SPRING_DATASOURCE_URL`), using Compose service names as hosts.
- Every microservice listens on port 8080 inside its container, the default of Spring Boot, and is published on the host at port 8080+n, where n is its position in the order the microservices were added, starting at 0: `order-service` on 8080, `inventory-service` on 8081 and `catalog-service` on 8082. A port already used by another service of `compose.yaml` (for example, 8083 by Kafka Connect) is skipped. The port of a microservice never changes once assigned.
- Microservices do not include their own Compose files or the Spring Boot Docker Compose integration.

## Consequences

- The whole system starts with `docker compose up -d --build` from the repository root.
- Microservices start only when their dependencies are ready, avoiding startup failures. A dependency without a healthcheck is only known to have started, so it must not be needed to start.
- A configuration error (a missing topic, a connector that does not run) stops `docker compose up` at its init service, with its message, instead of appearing later as a service that does not work.
- Init services remain as exited containers, and their scripts must be idempotent, since they run on every `docker compose up`.
- Every microservice runs from the same image that would be deployed.
- Every microservice can be called from the host at the same time, at a port known in advance. Inside the Compose network they all use 8080, so only the name of the service changes.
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

### Good: Configuration applied by a one-shot service that others wait for

```yaml
  kafka-topics-init:
    image: 'apache/kafka:4.4.0'
    entrypoint: ['/opt/portfolio/create-topics.sh']
    volumes:
      - './kafka/create-topics.sh:/opt/portfolio/create-topics.sh:ro'
      - './order-service/kafka/topics:/opt/portfolio/topics/order-service:ro'
    depends_on:
      kafka-1:
        condition: service_healthy

  kafka-connect:
    depends_on:
      kafka-topics-init:
        condition: service_completed_successfully
```

### Good: A dependency whose image has no shell

```yaml
  otel-collector:
    image: 'otel/opentelemetry-collector-contrib:0.167.0'
    # No healthcheck: the image has no shell or HTTP client to run it.

  order-service:
    depends_on:
      otel-collector:
        condition: service_started
```

### Good: Host ports assigned in order, the same port inside every container

```yaml
  order-service:
    ports:
      - '8080:8080'
  inventory-service:
    ports:
      - '8081:8080'
```

### Bad: The port changed inside the container

```yaml
  inventory-service:
    environment:
      - 'SERVER_PORT=8081'   # the healthcheck and the other services need to know the port of each microservice
    ports:
      - '8081:8081'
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

- [compose.yaml](../../../../compose.yaml): the services, their healthchecks and the init services.
- [kafka/create-topics.sh](../../../../kafka/create-topics.sh): the idempotent script of an init service.

## Related ADRs

- [ADR-0007: Database per microservice](../../architecture/0007-database-per-microservice.md)
- [ADR-0008: Multi-stage Docker images](0008-multi-stage-docker-images.md)
- [ADR-0010: Pinned container image versions](0010-pinned-container-image-versions.md)
- [ADR-0011: Credentials in environment files](0011-credentials-in-environment-files.md)

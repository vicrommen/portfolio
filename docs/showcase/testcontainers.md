# Testcontainers

## Overview

Integration tests run against real infrastructure (PostgreSQL and Kafka) started in Docker containers by Testcontainers, instead of in-memory substitutes or mocks. This catches problems that only appear with the real database or broker, and the tests need no infrastructure installed beyond Docker.

## Where it is used

- [order-service/src/test/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java): PostgreSQL and Kafka container definitions.
- [order-service/src/test/java/com/vromero/portfolio/order_service/OrderServiceApplicationTests.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/OrderServiceApplicationTests.java): test that loads the full application context against the containers.

## How it is used

- Containers are declared as Spring beans annotated with `@ServiceConnection`, so Spring Boot configures the datasource and Kafka connection from the running containers. No URLs, ports or credentials are written in test properties.
- Test classes import the shared `TestcontainersConfiguration`, so every integration test uses the same infrastructure setup.
- The PostgreSQL image is pinned (`postgres:18`), the same version used by the Docker Compose environment.
- `TestOrderServiceApplication` reuses the same configuration to run the application locally with `./gradlew bootTestRun`. This is the day-to-day development workflow: one command starts the service with its infrastructure, with no database to install and no credentials to configure.

## How to verify

1. Make sure Docker is running.
2. Run the tests:

   ```bash
   cd order-service
   ./gradlew test
   ```

   While the tests run, `docker ps` shows the PostgreSQL and Kafka containers. They are removed when the tests finish.

3. Run the application locally with its Testcontainers infrastructure:

   ```bash
   ./gradlew bootTestRun
   ```

   In another terminal, `curl http://localhost:8080/actuator/health` returns `"status":"UP"`. Stop it with `Ctrl+C`.

## Related ADRs

- [ADR-0010: Pinned container image versions](../adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../adrs/infrastructure/0012-local-development-with-testcontainers.md)

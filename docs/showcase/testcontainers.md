# Testcontainers

## Overview

Integration tests run against real infrastructure (PostgreSQL and Kafka) started in Docker containers by Testcontainers, instead of in-memory substitutes or mocks. This catches problems that only appear with the real database or broker, and the tests need no infrastructure installed beyond Docker.

## Where it is used

- [order-service/src/test/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java): PostgreSQL and Kafka container definitions.
- [order-service/src/test/java/com/vromero/portfolio/order_service/OrderServiceApplicationTests.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/OrderServiceApplicationTests.java): test that loads the full application context against the containers.

## How it is used

- Containers are declared as Spring beans annotated with `@ServiceConnection`, so Spring Boot configures the datasource and Kafka connection from the running containers. No URLs, ports or credentials are written in test properties.
- Test classes import the shared `TestcontainersConfiguration`, so every integration test uses the same infrastructure setup.
- `TestOrderServiceApplication` reuses the same configuration to run the whole application locally against containers.

## How to verify

1. Make sure Docker is running.
2. Run the tests:

   ```bash
   cd order-service
   ./gradlew test
   ```

   While the tests run, `docker ps` shows the PostgreSQL and Kafka containers. They are removed when the tests finish.

3. Optionally, run the application against Testcontainers instead of Docker Compose:

   ```bash
   ./gradlew bootTestRun
   ```

## Related ADRs

- None yet.

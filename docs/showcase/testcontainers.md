# Testcontainers

## Overview

Integration and end-to-end tests run against real infrastructure (currently PostgreSQL) started in Docker containers by Testcontainers, instead of in-memory substitutes or mocks. This catches problems that only appear with the real infrastructure, and the tests need no infrastructure installed beyond Docker.

Containers are shared singletons: they start once per test run and are reused by every test class, even when tests use different Spring configurations. This keeps the suite fast as it grows.

## Where it is used

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java): base class for integration and end-to-end tests, with the shared containers.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/ContainerImages.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/ContainerImages.java): container image versions, defined once.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java): test that loads the full application against the containers.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java) and [TestcontainersConfiguration.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java): run the application locally with its containers.

## How it is used

- Shared singleton containers: `AbstractIntegrationTest` declares the containers as `static final` fields and starts them once in a static initializer. They are not Spring beans and do not use the JUnit `@Container` extension, so they are not restarted per test class or duplicated per Spring context. Testcontainers removes them when the test JVM exits.
- `@ServiceConnection` on the container fields makes Spring Boot configure the datasource connection from the running containers. No URLs, ports or credentials are written in test properties.
- The base class starts the application on a random port (`@SpringBootTest(webEnvironment = RANDOM_PORT)`), so subclasses test it through its real HTTP interface.
- Image versions live in `ContainerImages` and are used both by the tests and by `bootTestRun`. The PostgreSQL image is pinned (`postgres:18`), the same version used by the Docker Compose environment.
- `./gradlew bootTestRun` runs the application locally with its containers. This is the day-to-day development workflow: one command starts the service with its infrastructure, with no database to install and no credentials to configure.

## How to verify

1. Make sure Docker is running.
2. Run the integration tests and check that each container is created only once:

   ```bash
   cd order-service
   ./gradlew integrationTest --info | grep "Creating container for image"
   ```

   Expected: one line per image (`postgres:18` and the `testcontainers/ryuk` cleanup container), regardless of how many test classes run.

3. Run the application locally with its Testcontainers infrastructure:

   ```bash
   ./gradlew bootTestRun
   ```

   In another terminal, `curl http://localhost:8080/actuator/health` returns `"status":"UP"`. Stop it with `Ctrl+C`.

## Related ADRs

- [ADR-0010: Pinned container image versions](../adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../adrs/infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0013: Shared containers for integration tests](../adrs/testing/0013-shared-containers-for-integration-tests.md)

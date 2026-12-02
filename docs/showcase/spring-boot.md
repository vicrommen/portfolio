# Spring Boot 4

## Overview

The Java microservices are built on Spring Boot 4.2. Spring Boot provides the embedded web server, auto-configuration of the datasource, database migrations with Flyway and production-ready endpoints with Actuator.

## Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): Spring Boot plugin and starters.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): application configuration.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java): runs the application locally with its infrastructure provided by Testcontainers.

## How it is used

- Configuration from the environment: the datasource is configured through standard variables such as `SPRING_DATASOURCE_URL`, so the same image runs in any environment without changes.
- Spring Boot Actuator exposes the health endpoint used to check that the service is up.
- Flyway is wired to run database migrations on startup (no migrations exist yet).
- For local development, `./gradlew bootTestRun` starts the application with the Testcontainers configuration used by the tests, so no database needs to be installed or configured.

## How to verify

1. Make sure Docker is running.
2. Start the service with its infrastructure:

   ```bash
   cd order-service
   ./gradlew bootTestRun
   ```

   The log shows Flyway connecting to a PostgreSQL 18 container and `Started OrderServiceApplication`.

3. In another terminal, check the health endpoint:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

   Expected: `"status":"UP"`.

4. Stop the application with `Ctrl+C`. Testcontainers removes the containers.

## Related ADRs

- [ADR-0012: Local development with Testcontainers](../adrs/infrastructure/0012-local-development-with-testcontainers.md)

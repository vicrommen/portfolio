# Spring Boot 4

## Overview

The Java microservices are built on Spring Boot 4.2. The project uses Spring Boot's development services so that the application can be started locally with a single command, without installing or configuring a database by hand.

## Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): Spring Boot plugin and starters.
- [order-service/compose.yaml](../../order-service/compose.yaml): PostgreSQL service for local development.
- [order-service/src/test/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java): runs the application against Testcontainers instead of Docker Compose.

## How it is used

- Docker Compose support (`spring-boot-docker-compose`): on `bootRun`, Spring Boot starts the services in `compose.yaml`, waits until they are healthy and configures the datasource automatically. No connection properties are written by hand.
- Spring Boot Actuator exposes the health endpoint used to check that the service is up.
- Flyway is wired to run database migrations on startup (no migrations exist yet).

## How to verify

1. Make sure Docker is running.
2. Start the service:

   ```bash
   cd order-service
   ./gradlew bootRun
   ```

   The log shows the PostgreSQL container being started by Docker Compose, Flyway connecting to it, and `Started OrderServiceApplication`.

3. In another terminal, check the health endpoint:

   ```bash
   curl -i http://localhost:8080/actuator/health
   ```

   Expected: `HTTP/1.1 200` with status `UP`.

4. Stop the application with `Ctrl+C`. Spring Boot stops the Docker Compose services.

## Related ADRs

- None yet.

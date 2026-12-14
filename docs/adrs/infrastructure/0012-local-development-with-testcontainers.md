# ADR-0012: Local development with Testcontainers

## Status

Accepted

## Context

When working on a single microservice, developers need to run it from the IDE or Gradle with its infrastructure available, with fast restarts. The root Compose environment ([ADR-0009](docker/0009-root-compose-development-environment.md)) runs every microservice in a container, so using it for this would make the local application and its container compete for the same port.

## Decision

- To develop a single microservice, run it with `./gradlew bootTestRun`. This starts the application with the same Testcontainers configuration used by the tests, which provides its infrastructure (database, broker).
- Each microservice provides a `Test<Microservice>Application` class in its integration test sources (`src/integrationTest`, see ADR-0022) that runs the application with its Testcontainers configuration; `bootTestRun` is configured to use that suite's classpath.
- `./gradlew bootRun` is not used for local development; it has no infrastructure configured.
- To run the whole system, use the root Compose environment.

## Consequences

- One command starts a microservice with its infrastructure, with no credentials or `.env` file needed.
- Local runs and tests use exactly the same infrastructure configuration.
- Each microservice is developed in isolation, without depending on the rest of the system.
- Data is lost on every restart because containers are recreated.

## Examples

### Good: Run the application with its Testcontainers infrastructure

```java
public class TestOrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(OrderServiceApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
```

```bash
./gradlew bootTestRun
```

### Bad: Run the application against the shared Compose environment

```yaml
spring:
  docker:
    compose:
      file: ../compose.yaml
```

## Real world examples

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java): runs the application with its Testcontainers configuration.
- [order-service/build.gradle](../../../order-service/build.gradle): `bootTestRun` configured with the classpath of the integration test suite.

## Related ADRs

- [ADR-0009: Root Compose development environment](docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](docker/0010-pinned-container-image-versions.md)

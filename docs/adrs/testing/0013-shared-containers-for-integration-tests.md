# ADR-0013: Shared containers for integration tests

## Status

Accepted

## Context

Integration and end-to-end tests run against real infrastructure (database, message broker) in Docker containers managed by Testcontainers.

Spring reuses a test context only when the test configuration is identical. Different mocks, properties, profiles or `@DirtiesContext` create a new context. If containers are Spring beans, every new context starts its own set of containers, and cached contexts keep them running until the JVM exits. Containers declared with `@Container` on a static field of a base class have a similar problem: the JUnit extension starts and stops them for each test class. Both cases multiply startup time and memory usage as the test suite grows.

## Decision

- Integration and end-to-end tests extend the abstract base class of their suite (ADR-0022): `AbstractIntegrationTest` in `src/integrationTest` and `AbstractEndToEndTest` in `src/endToEndTest`. Each suite runs in its own JVM, so each base class declares the containers of its suite.
- The base class declares each infrastructure container as a `static final` field annotated with `@ServiceConnection`, and starts them once per JVM in a static initializer with `Startables.deepStart(...)`.
- Containers are not Spring beans and do not use the `@Testcontainers` / `@Container` JUnit extension, so their lifecycle is independent of test classes and Spring contexts. Testcontainers (Ryuk) removes them when the JVM exits.
- The base class is annotated with `@SpringBootTest(webEnvironment = RANDOM_PORT)`, so subclasses test the application through its real HTTP port.
- Container images are defined once, as plain names in a `ContainerImages` class of the test fixtures (`utils/containers/`), and used by both base classes and by the Testcontainers configuration of `bootTestRun`. The fixtures do not depend on Testcontainers, so the unit tests do not get it.
- Tests must not modify shared infrastructure in a way that affects other tests (for example, dropping tables).
- Tests do not clean their data: each one creates its own, with new identifiers, and reads only that.
- A test that needs an empty database, because it searches, filters or counts, empties it before it runs, in a `@BeforeEach` that calls `emptyTheDatabase()` of the base class. It empties every table (`TRUNCATE ... CASCADE`, read from the catalog so that new tables are included), except the history of the migrations. Rolling back a transaction of the test does not work: in end-to-end tests the request runs in another thread and commits its own transaction.

## Consequences

- Each container is started once per test run, regardless of the number of test classes and Spring contexts.
- Subclasses can use different Spring configurations without paying for new containers.
- Container versions are defined in a single place.
- Tests share state in the same containers. Most tests isolate their data by its identifiers, and only those that need an empty database pay for emptying it. Tests cannot run in parallel against the same database, since emptying it would remove the data of another test.

## Examples

### Good: Test extending the base class with shared singleton containers

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(ContainerImages.POSTGRES);

    static {
        Startables.deepStart(POSTGRES).join();
    }
}

class CreateOrderTest extends AbstractIntegrationTest {
    // ...
}
```

### Bad: Containers as Spring beans imported by each test

```java
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CreateOrderTest {
}

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "feature.x=true") // new context, new containers
class CreateOrderWithFeatureTest {
}
```

## Real world examples

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java)
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java)
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java)
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java)

## Related ADRs

- [ADR-0010: Pinned container image versions](../infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../infrastructure/0012-local-development-with-testcontainers.md)

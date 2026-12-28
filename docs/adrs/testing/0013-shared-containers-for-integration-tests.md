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
- Container images are defined once, as plain names in a `ContainerImages` class of the test fixtures (`utils/containers/`), and used by both base classes and by the Testcontainers configuration of `bootTestRun`. The fixtures do not depend on Testcontainers, so the unit tests do not get it: a container shared through the fixtures of the shared kernel (`PortfolioRealmContainer`, [ADR-0023](0023-shared-test-fixtures.md)) declares it as a compile-only dependency, and receives its image from the `ContainerImages` of the microservice.
- Tests must not modify shared infrastructure in a way that affects other tests (for example, dropping tables). How tests isolate their data is defined in [ADR-0052](0052-test-data-isolation.md).
- The shared kernel has its own `AbstractIntegrationTest` and `ContainerImages`, for the integration tests of its adapters (for example, the outbox publisher, [ADR-0084](0084-published-event-tests.md)). It has no API, so its base class starts the application without a web server (`webEnvironment = NONE`), with a test application in its own package (`shared_kernel.testapplication`), outside the packages of the shared kernel, as the application of a microservice. Its images are pinned to the same versions as those of the microservices.
- Exception: the Kafka broker of the end-to-end tests is embedded (`@EmbeddedKafka`), not a container. It belongs to the Spring context, so a test with another configuration starts another broker ([ADR-0118](0118-consumed-event-tests.md)).
- Exception: an integration test of an adapter that needs only part of the application and an infrastructure that the rest of the suite does not use (for example, the security of the API against Keycloak) does not extend `AbstractIntegrationTest`. It loads only the slice under test (for example, `@WebMvcTest` with the controller and the security configuration), mocks what lies behind it, and declares its own container as a `static final` field started in a static initializer, with its image in `ContainerImages`. So the rest of the suite does not pay for that container, and the test does not start the database.

## Consequences

- Each container is started once per test run, regardless of the number of test classes and Spring contexts.
- Subclasses can use different Spring configurations without paying for new containers.
- Container versions are defined in a single place.
- Tests share state in the same containers, so they must isolate their data ([ADR-0052](0052-test-data-isolation.md)).
- The image of a container shared by the shared kernel and the microservices is declared in each `ContainerImages`, and is kept at the same version by hand.
- A test that uses the exception starts its own container and Spring context, which costs extra time once per test class; it is reserved for infrastructure that no other test of the suite needs.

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

### Good: The exception, a slice with its own container

```java
@WebMvcTest(PlaceOrderController.class)
@Import(SecurityConfiguration.class)
class KeycloakAccessTokenIntegrationTest {

    private static final PortfolioRealmContainer KEYCLOAK = new PortfolioRealmContainer(ContainerImages.KEYCLOAK);

    static {
        KEYCLOAK.start();
    }

    @MockitoBean
    private PlaceOrder placeOrder;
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
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/AbstractIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/AbstractIntegrationTest.java): the base class of the shared kernel, without a web server.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java): the exception, with its own Keycloak container.

## Related ADRs

- [ADR-0010: Pinned container image versions](../infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0023: Shared test fixtures](0023-shared-test-fixtures.md)
- [ADR-0052: Test data isolation](0052-test-data-isolation.md)
- [ADR-0084: Published event tests](0084-published-event-tests.md)
- [ADR-0118: Consumed event tests](0118-consumed-event-tests.md)

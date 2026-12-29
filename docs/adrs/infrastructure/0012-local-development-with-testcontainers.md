# ADR-0012: Local development with Testcontainers

## Status

Accepted

## Context

When working on a single microservice, developers need to run it from the IDE or Gradle with its infrastructure available, with fast restarts. The root Compose environment ([ADR-0009](docker/0009-root-compose-development-environment.md)) runs every microservice in a container, so using it for this would make the local application and its container compete for the same port.

## Decision

- To develop a single microservice, run it with `./gradlew bootTestRun`. This starts the application with the same Testcontainers configuration used by the tests, which provides its infrastructure (database, broker).
- Each microservice provides a `Test<Microservice>Application` class in its integration test sources (`src/integrationTest`, see ADR-0022) that runs the application with its Testcontainers configuration; `bootTestRun` is configured to use that suite's classpath.
- Infrastructure that Spring Boot connects to by itself (`@ServiceConnection`, such as the database) is a bean of the Testcontainers configuration. Infrastructure whose properties decide which auto-configurations apply, such as the identity provider (`issuer-uri`, `jwk-set-uri`, [ADR-0073](security/oauth2/0073-access-token-contract.md)), is started in `main` before the application and passed as arguments: properties registered by beans (`DynamicPropertyRegistrar`) arrive after those conditions are evaluated.
- The other microservices that the service calls are not started, nor taken from the Compose environment, whose Keycloak issues other tokens: `main` mocks them with the servers of the test fixtures (for example, `CatalogServer`, [ADR-0123](../testing/0123-tests-of-the-requests-to-other-microservices.md)), with some sample data, and passes their address as an argument.
- `main` logs what a developer needs to call the service, such as the URL of the identity provider, whose port changes on every start, and the ids of the sample data.
- `./gradlew bootRun` is not used for local development; it has no infrastructure configured.
- To run the whole system, use the root Compose environment.

## Consequences

- One command starts a microservice with its infrastructure, with no credentials or `.env` file needed.
- Local runs and tests use exactly the same infrastructure configuration.
- Each microservice is developed in isolation, without depending on the rest of the system. What the others answer is sample data, so how they work together is only seen in the Compose environment.
- Data is lost on every restart because containers are recreated.

## Examples

### Good: Run the application with its Testcontainers infrastructure

```java
public static void main(String[] args) {
    PortfolioRealmContainer keycloak = new PortfolioRealmContainer(ContainerImages.KEYCLOAK);
    keycloak.start();
    LOGGER.info("Access tokens issued by {} ...", keycloak.issuerUri());
    SpringApplication.from(OrderServiceApplication::main)
            .with(TestcontainersConfiguration.class)       // the database, with @ServiceConnection
            .run(withIdentityProvider(args, keycloak));    // --spring.security.oauth2.resourceserver.jwt.issuer-uri=...
}
```

### Bad: The identity provider as a bean with its properties registered by another bean

```java
@Bean
DynamicPropertyRegistrar identityProvider(PortfolioRealmContainer keycloak) {
    return registry -> registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", keycloak::issuerUri);
}   // too late: Spring Boot has already decided not to create the JwtDecoder, and the application fails to start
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
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java): the database as a bean with a service connection.
- [order-service/build.gradle](../../../order-service/build.gradle): `bootTestRun` configured with the classpath of the integration test suite.

## Related ADRs

- [ADR-0009: Root Compose development environment](docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](docker/0010-pinned-container-image-versions.md)
- [ADR-0074: Keycloak realm as code](security/keycloak/0074-keycloak-realm-as-code.md)
- [ADR-0123: Tests of the requests to other microservices](../testing/0123-tests-of-the-requests-to-other-microservices.md)

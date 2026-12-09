# Testing

How the code is tested: separate test suites, reusable test helpers and real infrastructure in containers.

## Test suites, object mothers and custom assertions

### Overview

Each kind of test has its own Gradle test suite, with its own source folder, dependencies and task: unit tests need nothing, integration tests use Spring and Testcontainers, and architecture tests use ArchUnit. Tests are written as readable scenarios using two reusable kinds of helper per tested object: an object mother, which creates instances for each scenario, and an assertions class, which checks expectations in domain terms. Both are shared by unit, integration and end-to-end tests, so test data and checks are defined once.

### Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): test suite declarations.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java): unit tests of the `OrderId` value object.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java): object mother.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java): custom assertions.
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java](../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java): enforces the test class suffix of each suite.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils): generic mothers and assertions for identifiers, shared by every microservice.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java](../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java): unit tests of the `Id` base class.

### How it is used

- Test suites:

  | Suite        | Source folder          | Task               | Class suffix      |
  |--------------|------------------------|--------------------|-------------------|
  | Unit         | `src/test`             | `test`             | `Test`            |
  | Integration  | `src/integrationTest`  | `integrationTest`  | `IntegrationTest` |
  | Architecture | `src/architectureTest` | `architectureTest` | `ArchTest`        |

  `./gradlew check` runs all of them, unit tests first. Testcontainers is only on the integration classpath and ArchUnit only on the architecture classpath.
- Naming and structure: test methods are named after the expected behaviour (`rejectsMalformedString`), and test bodies are split into `// Given`, `// When` and `// Then` blocks whose comments describe each step in plain language. The suffixes above are enforced by `TestNamingArchTest`, so a test in the wrong suite fails the build.
- Object mothers (`<Object>Mother`): static methods named after scenarios, such as `random()`, `withValue(...)` or `nonVersion4Value()`. Tests state which kind of object they use, not how it is built.
- Custom assertions (`<Object>Assertions`): static methods named after expectations, such as `assertEquals`, `assertCreatedFrom` or `assertRejected`, built on AssertJ. Each one checks everything that defines the expectation; for example, `assertEquals` checks both `equals` and `hashCode`.
- Shared location: mothers and assertions live under `utils/mothers/` and `utils/assertions/` in the `src/testFixtures` folder (Gradle `java-test-fixtures`), organized by domain, so the unit, integration and future end-to-end suites can all reuse them.
- Shared test fixtures: the shared kernel publishes generic fixtures for its building blocks (`IdMother`, `IdAssertions`), which define the invalid inputs and expected error messages once. Microservice fixtures such as `OrderIdAssertions` are thin typed wrappers around them.
- Unit tests have their own suite (`src/test`, `./gradlew test`) with no Spring context and no Testcontainers on the classpath, so they run in milliseconds and do not need Docker.

### How to verify

1. Run the unit tests:

   ```bash
   cd order-service
   ./gradlew test
   ```

   Expected: `BUILD SUCCESSFUL`, even with Docker stopped. The report in `build/reports/tests/test/index.html` lists the scenarios of each value object; for example, for `OrderIdTest`: generation, creation from UUID, equality, and rejection of null and non-version-4 values.

2. Run the shared kernel tests, which use the same generic fixtures:

   ```bash
   cd ../shared-kernel
   ./gradlew test
   cd ../order-service
   ```

   Expected: `BUILD SUCCESSFUL`, with tests for generation, creation, equality (including that two identifier types with the same value are not equal) and rejections.

3. Check that each suite only has its own dependencies:

   ```bash
   ./gradlew -q dependencies --configuration testRuntimeClasspath | grep -c org.testcontainers
   ./gradlew -q dependencies --configuration integrationTestRuntimeClasspath | grep -c org.testcontainers
   ```

   Expected: `0` for the unit suite and a non-zero count for the integration suite.

4. Run every suite, with Docker running:

   ```bash
   ./gradlew check
   ```

   Expected: the `test`, `architectureTest` and `integrationTest` tasks run in that order and the build succeeds. Each suite has its own report in `build/reports/tests/<suite>/index.html`.

5. Put a test in the wrong suite and watch the build fail:

   ```bash
   cat > src/test/java/com/vromero/portfolio/order_service/MisplacedIntegrationTest.java <<'EOF'
   package com.vromero.portfolio.order_service;
   import org.junit.jupiter.api.Test;
   class MisplacedIntegrationTest {
       @Test
       void runs() {
       }
   }
   EOF

   ./gradlew architectureTest
   rm src/test/java/com/vromero/portfolio/order_service/MisplacedIntegrationTest.java
   ```

   Expected: `TestNamingArchTest > unitTestsEndWithTest FAILED`, naming `MisplacedIntegrationTest`.

6. Read `OrderIdTest`: each test is a short scenario, described by its `// Given`, `// When` and `// Then` comments, that uses `OrderIdMother` for its data and `OrderIdAssertions` for its checks.

## Testcontainers

### Overview

Integration and end-to-end tests run against real infrastructure (currently PostgreSQL) started in Docker containers by Testcontainers, instead of in-memory substitutes or mocks. This catches problems that only appear with the real infrastructure, and the tests need no infrastructure installed beyond Docker.

Containers are shared singletons: they start once per test run and are reused by every test class, even when tests use different Spring configurations. This keeps the suite fast as it grows.

### Where it is used

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java): base class for integration and end-to-end tests, with the shared containers.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/ContainerImages.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/ContainerImages.java): container image versions, defined once.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java): test that loads the full application against the containers.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java) and [TestcontainersConfiguration.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java): run the application locally with its containers.

### How it is used

- Shared singleton containers: `AbstractIntegrationTest` declares the containers as `static final` fields and starts them once in a static initializer. They are not Spring beans and do not use the JUnit `@Container` extension, so they are not restarted per test class or duplicated per Spring context. Testcontainers removes them when the test JVM exits.
- `@ServiceConnection` on the container fields makes Spring Boot configure the datasource connection from the running containers. No URLs, ports or credentials are written in test properties.
- The base class starts the application on a random port (`@SpringBootTest(webEnvironment = RANDOM_PORT)`), so subclasses test it through its real HTTP interface.
- Image versions live in `ContainerImages` and are used both by the tests and by `bootTestRun`. The PostgreSQL image is pinned (`postgres:18`), the same version used by the Docker Compose environment.
- `./gradlew bootTestRun` runs the application locally with its containers. This is the day-to-day development workflow: one command starts the service with its infrastructure, with no database to install and no credentials to configure.

### How to verify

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

- [ADR-0022: Separate test suites](../adrs/testing/0022-separate-test-suites.md)
- [ADR-0024: Test naming and structure](../adrs/testing/0024-test-naming-and-structure.md)
- [ADR-0023: Shared test fixtures](../adrs/testing/0023-shared-test-fixtures.md)
- [ADR-0020: Object mothers](../adrs/testing/0020-object-mothers.md)
- [ADR-0021: Custom assertions](../adrs/testing/0021-custom-assertions.md)
- [ADR-0010: Pinned container image versions](../adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../adrs/infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0013: Shared containers for integration tests](../adrs/testing/0013-shared-containers-for-integration-tests.md)

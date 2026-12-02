# Test suites, object mothers and custom assertions

## Overview

Each kind of test has its own Gradle test suite, with its own source folder, dependencies and task: unit tests need nothing, integration tests use Spring and Testcontainers, and architecture tests use ArchUnit. Tests are written as readable scenarios using two reusable kinds of helper per tested object: an object mother, which creates instances for each scenario, and an assertions class, which checks expectations in domain terms. Both are shared by unit, integration and end-to-end tests, so test data and checks are defined once.

## Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): test suite declarations.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java): unit tests of the `OrderId` value object.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java): object mother.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java): custom assertions.
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java](../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java): enforces the test class suffix of each suite.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils): generic mothers and assertions for identifiers, shared by every microservice.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/IdTest.java](../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/IdTest.java): unit tests of the `Id` base class.

## How it is used

- Test suites:

  | Suite        | Source folder          | Task               | Class suffix      |
  |--------------|------------------------|--------------------|-------------------|
  | Unit         | `src/test`             | `test`             | `Test`            |
  | Integration  | `src/integrationTest`  | `integrationTest`  | `IntegrationTest` |
  | Architecture | `src/architectureTest` | `architectureTest` | `ArchTest`        |

  `./gradlew check` runs all of them, unit tests first. Testcontainers is only on the integration classpath and ArchUnit only on the architecture classpath.
- Naming and structure: test methods are named after the expected behaviour (`rejectsMalformedString`), and test bodies are split into `// Given`, `// When` and `// Then` blocks whose comments describe each step in plain language. The suffixes above are enforced by `TestNamingArchTest`, so a test in the wrong suite fails the build.
- Object mothers (`<Object>Mother`): static methods named after scenarios, such as `random()`, `withValue(...)` or `malformedValue()`. Tests state which kind of object they use, not how it is built.
- Custom assertions (`<Object>Assertions`): static methods named after expectations, such as `assertEquals`, `assertCreatedFrom` or `assertRejected`, built on AssertJ. Each one checks everything that defines the expectation; for example, `assertEquals` checks both `equals` and `hashCode`.
- Shared location: mothers and assertions live under `utils/mothers/` and `utils/assertions/` in the `src/testFixtures` folder (Gradle `java-test-fixtures`), organized by domain, so the unit, integration and future end-to-end suites can all reuse them.
- Shared test fixtures: the shared kernel publishes generic fixtures for its building blocks (`IdMother`, `IdAssertions`), which define the invalid inputs and expected error messages once. Microservice fixtures such as `OrderIdAssertions` are thin typed wrappers around them.
- Unit tests have their own suite (`src/test`, `./gradlew test`) with no Spring context and no Testcontainers on the classpath, so they run in milliseconds and do not need Docker.

## How to verify

1. Run the `OrderId` unit tests:

   ```bash
   cd order-service
   ./gradlew test
   ```

   Expected: `BUILD SUCCESSFUL`, even with Docker stopped. The report in `build/reports/tests/test/index.html` lists the scenarios: generation, creation from UUID and string, equality, and rejection of null, malformed and non-version-4 values.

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

## Related ADRs

- [ADR-0022: Separate test suites](../adrs/testing/0022-separate-test-suites.md)
- [ADR-0024: Test naming and structure](../adrs/testing/0024-test-naming-and-structure.md)
- [ADR-0023: Shared test fixtures](../adrs/testing/0023-shared-test-fixtures.md)
- [ADR-0020: Object mothers](../adrs/testing/0020-object-mothers.md)
- [ADR-0021: Custom assertions](../adrs/testing/0021-custom-assertions.md)

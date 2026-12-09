# ADR-0022: Separate test suites

## Status

Accepted

## Context

Unit, integration and architecture tests have different costs and purposes. Unit tests run in milliseconds and need nothing; integration tests start a Spring context and Docker containers; architecture tests check the structure of the production code. Running all of them in a single `test` task forces Docker on every run, mixes their dependencies on one classpath, and does not let the build or a pipeline run or report them separately.

## Decision

Each Java microservice has three test suites, declared with Gradle's JVM Test Suite plugin. Each suite has its own source folder, dependencies and Gradle task:

| Suite        | Source folder          | Task               | Contents                                                       |
|--------------|------------------------|--------------------|----------------------------------------------------------------|
| Unit         | `src/test`             | `test`             | Domain logic and conversions, such as mappers and input records ([ADR-0045](0045-application-service-tests.md)). No Spring context, no containers. |
| Integration  | `src/integrationTest`  | `integrationTest`  | Spring context with Testcontainers infrastructure.             |
| Architecture | `src/architectureTest` | `architectureTest` | ArchUnit rules over the production classes.                    |

- Each suite declares only the dependencies it needs: Testcontainers and the Spring Boot test starters only in `integrationTest`, ArchUnit only in `architectureTest`.
- Test helpers shared between suites (object mothers and custom assertions) live in `src/testFixtures`, using Gradle's `java-test-fixtures` plugin.
- The shared kernel has the unit and architecture suites. It also publishes its reusable ArchUnit rules as a separate `architecture-fixtures` feature (`src/architectureFixtures`), consumed only by the architecture suites ([ADR-0019](0019-architecture-tests.md)).
- `check` runs all three suites; `integrationTest` and `architectureTest` run after `test`, so the fastest feedback comes first.
- The local development launcher (`Test<Microservice>Application`) lives in the integration suite, and `bootTestRun` uses that suite's classpath.
- End-to-end tests, when introduced, will be a further suite with the same structure. They cover the orchestration of the application services ([ADR-0045](0045-application-service-tests.md)).

## Consequences

- Unit tests run without Docker and give feedback in seconds.
- Each suite can be run, reported and placed in a pipeline stage on its own.
- A dependency that belongs to one kind of test cannot leak into another.
- More build configuration than a single `test` task, and `bootTestRun` must be pointed at the integration suite explicitly.

## Examples

### Good: Each kind of test in its own suite

```text
src/
  test/java/.../order/domain/OrderIdTest.java
  integrationTest/java/.../AbstractIntegrationTest.java
  architectureTest/java/.../HexagonalArchTest.java
  testFixtures/java/.../utils/mothers/order/OrderIdMother.java
```

### Bad: All kinds of test mixed in `src/test`

```text
src/
  test/java/.../OrderIdTest.java          # needs nothing
  test/java/.../OrderApiTest.java         # needs Docker
  test/java/.../HexagonalArchTest.java    # needs ArchUnit
```

## Real world examples

- [order-service/build.gradle](../../../order-service/build.gradle): suite declarations and `bootTestRun` configuration.
- [order-service/src/](../../../order-service/src): `test`, `integrationTest`, `architectureTest` and `testFixtures` source folders.

## Related ADRs

- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0019: Architecture tests](0019-architecture-tests.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0024: Test naming and structure](0024-test-naming-and-structure.md)
- [ADR-0012: Local development with Testcontainers](../infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0045: Application service tests](0045-application-service-tests.md)

# ADR-0022: Separate test suites

## Status

Accepted

## Context

Unit, contract, integration, end-to-end and architecture tests have different costs and purposes. Unit tests run in milliseconds and need nothing; contract tests check, with a library of their own, the messages exchanged with other services; integration tests start a Spring context and Docker containers; architecture tests check the structure of the production code. Running all of them in a single `test` task forces Docker on every run, mixes their dependencies on one classpath, and does not let the build or a pipeline run or report them separately.

## Decision

Each Java microservice has these test suites, declared with Gradle's JVM Test Suite plugin. Each suite has its own source folder, dependencies and Gradle task:

| Suite        | Source folder          | Task               | Contents                                                       |
|--------------|------------------------|--------------------|----------------------------------------------------------------|
| Unit         | `src/test`             | `test`             | Domain logic and conversions, such as mappers and input records ([ADR-0045](0045-application-service-tests.md)). No Spring context, no containers. |
| Contract     | `src/contractTest`     | `contractTest`     | The messages exchanged with other services, against the contracts between them ([ADR-0119](0119-contract-tests.md)). Only in the services that consume messages of another one or produce them for it. No Spring context, no containers. |
| Integration  | `src/integrationTest`  | `integrationTest`  | Each adapter against its real infrastructure (for example, a repository against the database), with Testcontainers. |
| End-to-end   | `src/endToEndTest`     | `endToEndTest`     | Each use case through its HTTP API or the event that runs it ([ADR-0118](0118-consumed-event-tests.md)), with the infrastructure of the service in Testcontainers and external services mocked ([ADR-0051](0051-end-to-end-tests.md)). |
| Architecture | `src/architectureTest` | `architectureTest` | ArchUnit rules over the production classes.                    |

- Each suite declares only the dependencies it needs: Testcontainers and the Spring Boot test starters only in `integrationTest` and `endToEndTest`, ArchUnit only in `architectureTest`, Pact only in `contractTest`.
- Test helpers shared between suites (object mothers and custom assertions) live in `src/testFixtures`, using Gradle's `java-test-fixtures` plugin.
- The shared kernel has the unit, integration and architecture suites: its integration suite tests the adapters of its features (for example, the outbox publisher) with a test application of its own ([ADR-0013](0013-shared-containers-for-integration-tests.md)), and takes the versions of its libraries from the Spring Boot BOM. It also publishes its reusable ArchUnit rules as a separate `architecture-fixtures` feature (`src/architectureFixtures`), consumed only by the architecture suites ([ADR-0019](0019-architecture-tests.md)).
- `check` runs every suite; `contractTest`, `integrationTest`, `endToEndTest` and `architectureTest` run after `test`, so the fastest feedback comes first.
- End-to-end tests are the safety net for refactoring and cover the orchestration of the application services ([ADR-0045](0045-application-service-tests.md)); how they are written is defined in [ADR-0051](0051-end-to-end-tests.md).

## Consequences

- Unit tests run without Docker and give feedback in seconds.
- Each suite can be run, reported and placed in a pipeline stage on its own.
- A dependency that belongs to one kind of test cannot leak into another.
- More build configuration than a single `test` task.

## Examples

### Good: Each kind of test in its own suite

```text
src/
  test/java/.../order/domain/OrderIdTest.java
  contractTest/java/.../ProductEventsContractTest.java
  integrationTest/java/.../AbstractIntegrationTest.java
  endToEndTest/java/.../order/PlaceOrderEndToEndTest.java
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

- [order-service/build.gradle](../../../order-service/build.gradle): suite declarations.
- [shared-kernel/build.gradle](../../../shared-kernel/build.gradle): the suites of the shared kernel, with its integration suite.
- [order-service/src/](../../../order-service/src): `test`, `integrationTest`, `architectureTest` and `testFixtures` source folders.

## Related ADRs

- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0019: Architecture tests](0019-architecture-tests.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0024: Test naming and structure](0024-test-naming-and-structure.md)
- [ADR-0012: Local development with Testcontainers](../infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0045: Application service tests](0045-application-service-tests.md)
- [ADR-0119: Contract tests](0119-contract-tests.md)

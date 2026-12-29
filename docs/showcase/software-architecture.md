# Software architecture

How the code of each microservice is structured, and how that structure is enforced.

## Hexagonal architecture

### Overview

Each microservice is organized by business domain first and, inside each domain, by the layers of hexagonal architecture: `domain`, `application` and `infrastructure`. Dependencies always point inwards, so the business rules never depend on frameworks, databases or transport protocols. These rules are not only documented: they are enforced by automated architecture tests written with ArchUnit, which fail the build on any violation.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/](../../order-service/src/main/java/com/vromero/portfolio/order_service/order): the `order` domain with its three layers.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel): shared building blocks, with the same three layers.
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/HexagonalArchRules.java](../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/HexagonalArchRules.java): the architecture rules, written once in the shared kernel.
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java](../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java) and [shared-kernel/src/architectureTest/java/com/vromero/portfolio/shared_kernel/HexagonalArchTest.java](../../shared-kernel/src/architectureTest/java/com/vromero/portfolio/shared_kernel/HexagonalArchTest.java): apply them to each project.

### How it is used

- Package by domain, then by layer: the first level under the base package is the business domain (`order/`), and the second level is the layer. A large domain layer is split again by business concept (`domain/address/`, `domain/line/`, `domain/status/`, `domain/timestamp/`), not by kind of class, so each value object sits next to the exceptions it raises. The domain events of an aggregate live together in `domain/event/`.
- Dependency rule: `infrastructure` -> `application` -> `domain`. An inner layer never depends on an outer one.
- Framework-free domain: domain classes depend only on the Java standard library and on other domain code, including the shared kernel's `Id` base class.
- ArchUnit enforces both rules on the production code in their own test suite (`./gradlew architectureTest`, also part of `./gradlew check`), without starting Spring or containers. Rules are matched by package name, so new domains are covered automatically.
- The rules are defined once in the shared kernel and applied by every Java project, including the shared kernel itself, so a new microservice gets them with a three-line test class. ArchUnit is published as a separate Gradle feature, so it only reaches the architecture test suites.

### How to verify

1. Run the architecture tests:

   ```bash
   cd order-service
   ./gradlew architectureTest
   ```

   Expected: `BUILD SUCCESSFUL`.

2. Introduce a violation: create a domain class that depends on Spring and on the application layer.

   ```bash
   cat > src/main/java/com/vromero/portfolio/order_service/order/application/TemporaryUseCase.java <<'EOF'
   package com.vromero.portfolio.order_service.order.application;
   public class TemporaryUseCase {}
   EOF

   cat > src/main/java/com/vromero/portfolio/order_service/order/domain/TemporaryViolation.java <<'EOF'
   package com.vromero.portfolio.order_service.order.domain;
   import com.vromero.portfolio.order_service.order.application.TemporaryUseCase;
   @org.springframework.stereotype.Component
   public class TemporaryViolation {
       TemporaryUseCase useCase = new TemporaryUseCase();
   }
   EOF

   ./gradlew architectureTest
   ```

   Expected: both `layerDependenciesPointInwards` and `domainIsFrameworkFree` fail, and the report explains each violation and the ADR it breaks.

3. Remove the temporary classes:

   ```bash
   rm src/main/java/com/vromero/portfolio/order_service/order/application/TemporaryUseCase.java \
      src/main/java/com/vromero/portfolio/order_service/order/domain/TemporaryViolation.java
   ```

## Application services

### Overview

The application layer holds the use cases. Each use case is one small class named after the business action, such as `PlaceOrder`, which orchestrates the domain: it converts its input into value objects, calls the aggregate and stores it in one transaction. Business rules stay in the domain, and adapters such as REST controllers depend only on plain Java types, never on the domain model.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java): the use case of placing an order.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/Line.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/Line.java): the record of a line of the order to place, which converts itself into value objects.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/LineTest.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/LineTest.java): the test of that conversion.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java): the use case of requesting the cancellation of an order, which loads it, changes it on the version the client read and saves it only if it changed.

### How it is used

- One class and one folder per use case, named after its verb, without technical suffixes: `application/place/PlaceOrder.java`, with a single public method `place(...)`.
- Input is scalars and standard Java types (`UUID`, `String`, `BigDecimal`, `Currency`): adapters convert their transport format into them, and the domain validates everything. Output is the aggregate as stored, with its version, so adapters build their response without reading it again.
- Structured input, such as the lines of an order, is a record that converts itself into value objects, so the service only orchestrates.
- Each use case is a Spring `@Service` whose method is `@Transactional`, read-only when the use case only reads, with its dependencies (its ports and the clock) in the constructor. `PlaceOrder` is the exception: it asks another service for the prices first, and opens the transaction only to store the order, so a slow answer does not keep a connection to the database busy.
- Orchestration is not unit tested, since such tests would only mirror the structure of the code: end-to-end tests cover it. The conversions of input records are unit tested by their result.

### How to verify

1. Run the tests of the use case's input conversion:

   ```bash
   cd order-service
   ./gradlew test --tests '*.application.place.*'
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/test/index.html` lists `LineTest`, which checks that every line keeps every part and that missing lines reach the domain to be rejected.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../adrs/architecture/0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](../adrs/architecture/0015-package-by-domain-then-layer.md)
- [ADR-0019: Architecture tests](../adrs/testing/0019-architecture-tests.md)
- [ADR-0042: Application services](../adrs/architecture/application/0042-application-services.md)
- [ADR-0043: Application service input and output](../adrs/architecture/application/0043-application-service-input-and-output.md)
- [ADR-0044: Transactional application services](../adrs/architecture/application/0044-transactional-application-services.md)
- [ADR-0045: Application service tests](../adrs/testing/0045-application-service-tests.md)
- [ADR-0065: Domain enums as application input](../adrs/architecture/application/0065-domain-enums-as-application-input.md)

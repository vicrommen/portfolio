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

## Related ADRs

- [ADR-0014: Hexagonal architecture](../adrs/architecture/0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](../adrs/architecture/0015-package-by-domain-then-layer.md)
- [ADR-0019: Architecture tests](../adrs/testing/0019-architecture-tests.md)

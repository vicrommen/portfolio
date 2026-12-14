# ADR-0019: Architecture tests

## Status

Accepted

## Context

Architecture rules written only in documentation erode over time: a single import from the wrong layer goes unnoticed in review and becomes a precedent. The hexagonal architecture rules of [ADR-0014](../architecture/0014-hexagonal-architecture.md) need to be checked automatically.

## Decision

- The architecture rules are written once with ArchUnit, in the shared kernel's architecture fixtures (`shared-kernel/src/architectureFixtures`, published as the `architecture-fixtures` Gradle feature so that ArchUnit only reaches the architecture test suites).
- Every Java project, including the shared kernel itself, has a `HexagonalArchTest` class in its architecture test suite (`src/architectureTest`, see [ADR-0022](0022-separate-test-suites.md)) that applies them with `ArchTests.in(HexagonalArchRules.class)`.
- The rules analyze the production code only (`ImportOptions.ProductionCode`) and enforce at least:
  - Layer dependencies point inwards: `infrastructure` may not be accessed by any layer, `application` may only be accessed by `infrastructure`, and `domain` may only be accessed by `application` and `infrastructure`.
  - The `domain` layer only depends on the Java standard library and on other domain packages (including the shared kernel domain), so it stays framework-free.
- Layers are matched by package name (`..domain..`, `..application..`, `..infrastructure..`), so the rules apply to every domain of the microservice without changes.
- Each rule states the ADR it enforces in its `because(...)` clause, so a failure points to the reason.
- Other shared rule sets follow the same pattern, each applied by its own `*ArchTest` class (for example, `ValueObjectArchRules` for [ADR-0025](../architecture/0025-text-sizes.md)).
- Rules that must always find classes (for example, every project has a `domain` package) do not allow an empty result, so a misconfigured import fails the build instead of passing silently.
- Architecture tests do not start Spring or containers.
- The ArchUnit version is declared in the version catalog, since it is not managed by the Spring Boot BOM. The shared kernel only declares a preferred version, so each project chooses its own ([ADR-0058](../architecture/0058-shared-kernel-library-versions.md)).

## Consequences

- Architecture violations fail the build immediately, before review.
- New domains are covered automatically.
- Rules that are not expressible as dependencies (for example, naming of use cases) still need review or additional rules.

## Examples

### Good: Rule that enforces the dependency direction and explains why

```java
@ArchTest
static final ArchRule layerDependenciesPointInwards = layeredArchitecture()
        .consideringOnlyDependenciesInLayers()
        .withOptionalLayers(true)
        .layer("Domain").definedBy("..domain..")
        .layer("Application").definedBy("..application..")
        .layer("Infrastructure").definedBy("..infrastructure..")
        .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
        .whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure")
        .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure")
        .because("dependencies must point inwards: infrastructure -> application -> domain (ADR-0014)");
```

### Bad: Architecture rules only in documentation

```java
// order/domain
@Component // nothing stops the domain from depending on Spring
public class Order {
    private final CreateOrderUseCase useCase; // nothing stops domain -> application
}
```

## Real world examples

- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/HexagonalArchRules.java](../../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/HexagonalArchRules.java): the shared rules.
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java](../../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java)
- [shared-kernel/src/architectureTest/java/com/vromero/portfolio/shared_kernel/HexagonalArchTest.java](../../../shared-kernel/src/architectureTest/java/com/vromero/portfolio/shared_kernel/HexagonalArchTest.java)

## Related ADRs

- [ADR-0014: Hexagonal architecture](../architecture/0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](../architecture/0015-package-by-domain-then-layer.md)
- [ADR-0017: Shared kernel](../architecture/0017-shared-kernel.md)

# ADR-0019: Architecture tests

## Status

Accepted

## Context

Architecture rules written only in documentation erode over time: a single import from the wrong layer goes unnoticed in review and becomes a precedent. The hexagonal architecture rules of [ADR-0014](../architecture/0014-hexagonal-architecture.md) need to be checked automatically.

## Decision

- Each Java microservice has a `HexagonalArchTest` class, written with ArchUnit, in its own architecture test suite (`src/architectureTest`, see [ADR-0022](0022-separate-test-suites.md)).
- It analyzes the production code only (the compiled classes of `src/main`) and enforces at least these rules:
  - Layer dependencies point inwards: `infrastructure` may not be accessed by any layer, `application` may only be accessed by `infrastructure`, and `domain` may only be accessed by `application` and `infrastructure`.
  - The `domain` layer only depends on the Java standard library and on other domain packages (including the shared kernel domain), so it stays framework-free.
- Layers are matched by package name (`..domain..`, `..application..`, `..infrastructure..`), so the rules apply to every domain of the microservice without changes.
- Each rule states the ADR it enforces in its `because(...)` clause, so a failure points to the reason.
- Architecture tests do not start Spring or containers.
- The ArchUnit version is declared in the version catalog, since it is not managed by the Spring Boot BOM.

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

- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java](../../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java)

## Related ADRs

- [ADR-0014: Hexagonal architecture](../architecture/0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](../architecture/0015-package-by-domain-then-layer.md)

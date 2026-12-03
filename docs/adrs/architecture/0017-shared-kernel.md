# ADR-0017: Shared kernel

## Status

Accepted

## Context

Several microservices need the same domain building blocks, such as identifiers and common validations. Writing them in each microservice duplicates code and lets the rules drift apart; for example, each service could validate identifiers differently.

## Decision

- A `shared-kernel` module in the repository root contains a thin layer of code shared by the Java microservices.
- It only contains generic building blocks that must behave identically across the platform. Business logic specific to a domain never goes into the shared kernel. Its `domain` layer currently contains:
  - Base classes for value objects: `Value<T>`, `TextValue` with `ShortText`, `MediumText` and `LongText`, and `Id` ([ADR-0016](0016-value-objects.md), [ADR-0018](0018-identifiers.md), [ADR-0025](0025-text-sizes.md)).
  - Shared validations: `Validations`, `Text` and `Uuid`, plus `ValueUtils` to validate values that are not value objects.
  - The public names of value objects: `@ValueObjectName` and `ValueObjectNames`.
  - Domain exceptions: `DomainException`, `InvalidValueException` and one subclass per kind of rejected value.
- It follows the hexagonal layers of [ADR-0014](0014-hexagonal-architecture.md) directly under its base package: `domain/`, `application/` and `infrastructure/`, each with a `package-info.java`.
- Its `domain` layer is framework-free, so it can be used from any microservice's domain layer.
- It is a standalone Gradle project (`java-library`) consumed by each microservice through a Gradle composite build (`includeBuild '../shared-kernel'` in the microservice's `settings.gradle`), declared in the version catalog as `com.vromero.portfolio:shared-kernel`. No artifact is published.
- Changes to the shared kernel must keep it small and stable, since they affect every microservice.
- Its production code has no third-party dependencies, so it imposes no library or version on any microservice.
- Libraries exposed through its test and architecture fixtures (for example, AssertJ and ArchUnit) are declared with preferred versions (`{ prefer = "..." }` in its version catalog): a consumer gets them if it declares nothing, and its own version wins otherwise. The shared kernel never sets a minimum version for a microservice.

## Consequences

- Common rules, such as identifier validation, are defined once and applied the same way everywhere.
- No duplicated building blocks across microservices.
- Microservices are coupled to the shared kernel: a change in it can affect all of them, so it must stay thin.
- Docker images must be built with the repository root as build context so they can include the shared kernel ([ADR-0008](../infrastructure/docker/0008-multi-stage-docker-images.md)).
- Microservices written in other languages cannot use it and must apply the same rules on their own.

## Examples

### Good: Generic building block in the shared kernel

```text
shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/
    domain/
        Value.java
        TextValue.java
        ShortText.java
        Id.java
        Validations.java
        InvalidValueException.java
    application/
    infrastructure/
```

### Bad: Domain-specific logic in the shared kernel

```text
shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/
    domain/
        OrderStatus.java
        PriceCalculator.java
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Value.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Value.java): base class of single-value value objects.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Validations.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Validations.java): shared validations for mandatory values, used by value objects and aggregates.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Text.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Text.java): shared text validations used by value objects.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Uuid.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Uuid.java): shared UUID validations used by identifiers.
- [shared-kernel/](../../../shared-kernel)
- [order-service/settings.gradle](../../../order-service/settings.gradle)

## Related ADRs

- [ADR-0023: Shared test fixtures](../testing/0023-shared-test-fixtures.md)
- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0018: Identifiers](0018-identifiers.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0025: Text sizes](0025-text-sizes.md)

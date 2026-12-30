# ADR-0017: Shared kernel

## Status

Accepted

## Context

Several microservices need the same domain building blocks, such as identifiers and common validations. Writing them in each microservice duplicates code and lets the rules drift apart; for example, each service could validate identifiers differently.

## Decision

- A `shared-kernel` module in the repository root contains a thin layer of code shared by the Java microservices.
- It only contains generic building blocks that must behave identically across the platform (for example, base classes for value objects, shared validations and domain exceptions). Business logic specific to a domain never goes into the shared kernel. Its contents are not listed here: the module itself is the reference.
- It follows the hexagonal layers of [ADR-0014](0014-hexagonal-architecture.md) directly under its base package: `domain/`, `application/` and `infrastructure/`, each with a `package-info.java`.
- Its `domain` layer is framework-free, so it can be used from any microservice's domain layer.
- Its `domain` layer is split by building block, as [ADR-0015](0015-package-by-domain-then-layer.md) splits a domain layer by business concept: the building blocks are the business of the shared kernel. The `domain/` package keeps the base of every value object (`Value`, its public name and the shared validations) and the hierarchy of domain exceptions; each other building block (`aggregate/`, `id/`, `text/`, `number/`, `money/`, `time/`, `list/`, `criteria/`) lives in its own subpackage, together with the exceptions it raises.
- It is a standalone Gradle project (`java-library`) consumed by each microservice through a Gradle composite build (`includeBuild '../shared-kernel'` in the microservice's `settings.gradle`), declared in the version catalog as `com.vromero.portfolio:shared-kernel`. No artifact is published.
- Changes to the shared kernel must keep it small and stable, since they affect every microservice.
- Its production code has no third-party dependencies, so it imposes no library or version on any microservice. The Spring Boot configuration it shares is defined in [ADR-0057](0057-shared-spring-boot-configuration.md), and the versions of the libraries it exposes in [ADR-0058](0058-shared-kernel-library-versions.md).
- Adapters that every microservice would write in the same way, together with their tables, live in features of their own that a microservice requires only when it needs them (for example, the `outbox-events` feature, [ADR-0080](../infrastructure/database/0080-outbox-table.md), with its migration, [ADR-0079](../infrastructure/database/0079-shared-kernel-migrations.md)). They are tested in the integration suite of the shared kernel, against their real infrastructure.

## Consequences

- Common rules, such as identifier validation, are defined once and applied the same way everywhere.
- No duplicated building blocks across microservices.
- Microservices are coupled to the shared kernel: a change in it can affect all of them, so it must stay thin.
- Docker images must be built with the repository root as build context so they can include the shared kernel ([ADR-0008](../infrastructure/docker/0008-multi-stage-docker-images.md)).
- Microservices written in other languages cannot use it and must apply the same rules on their own.
- The architecture fixtures do not depend on the production code, so their rules name the classes they check as strings (for example, `"...shared_kernel.domain.money.Money"`). Moving one of those classes does not break the compilation, so every name goes through `ClassNames.existing(...)`, which checks that the class exists when the rules are loaded: a stale name fails the architecture suite, naming the class, instead of making the rule match nothing and pass.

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
- [shared-kernel/](../../../shared-kernel)
- [order-service/settings.gradle](../../../order-service/settings.gradle)

## Related ADRs

- [ADR-0023: Shared test fixtures](../testing/0023-shared-test-fixtures.md)
- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](0015-package-by-domain-then-layer.md)
- [ADR-0018: Identifiers](0018-identifiers.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0025: Text sizes](0025-text-sizes.md)
- [ADR-0057: Shared Spring Boot configuration](0057-shared-spring-boot-configuration.md)
- [ADR-0058: Shared kernel library versions](0058-shared-kernel-library-versions.md)
- [ADR-0079: Shared kernel migrations](../infrastructure/database/0079-shared-kernel-migrations.md)
- [ADR-0080: Outbox table](../infrastructure/database/0080-outbox-table.md)

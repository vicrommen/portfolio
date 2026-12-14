# ADR-0058: Shared kernel library versions

## Status

Accepted

## Context

The test fixtures, architecture fixtures and `spring` feature of the shared kernel expose libraries to the microservices (AssertJ, ArchUnit, Spring Boot). A required version would force every microservice onto it, and upgrading a library in one microservice would mean upgrading the shared kernel and every other microservice first.

## Decision

- Libraries exposed through the test fixtures, the architecture fixtures and the `spring` feature are declared with preferred versions (`{ prefer = "..." }` in the version catalog of the shared kernel): a consumer gets them if it declares nothing, and its own version wins otherwise.
- The shared kernel never sets a minimum version for a microservice.

## Consequences

- Each microservice upgrades its libraries on its own.
- The shared kernel is built and tested with its preferred versions, so a microservice with an older or newer version may find an incompatibility that the shared kernel did not.

## Examples

### Good: A preferred version

```toml
[versions]
assertj = { prefer = "3.27.7" }
```

### Bad: A required version imposed on every consumer

```toml
[versions]
assertj = { strictly = "3.27.7" }
```

## Real world examples

- [shared-kernel/gradle/libs.versions.toml](../../../shared-kernel/gradle/libs.versions.toml): the preferred versions.
- [order-service/gradle/libs.versions.toml](../../../order-service/gradle/libs.versions.toml): a consumer that chooses its own versions.

## Related ADRs

- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0057: Shared Spring Boot configuration](0057-shared-spring-boot-configuration.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
- [ADR-0023: Shared test fixtures](../testing/0023-shared-test-fixtures.md)

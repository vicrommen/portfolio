# ADR-0005: Use LTS runtime versions

## Status

Accepted

## Context

Language runtimes such as the JDK ship frequent releases, but only some of them are Long-Term Support (LTS) releases. Non-LTS releases stop receiving updates as soon as the next release ships (every six months for the JDK), which forces frequent upgrades to keep receiving security and bug fixes.

## Decision

- Every microservice targets the latest LTS version of its language runtime.
- Non-LTS versions are not used, even if they offer newer features.
- Moving to a new LTS version is a deliberate change recorded in the ADR that sets the version for that runtime.

## Consequences

- Runtimes receive security and bug fixes for years without forced upgrades.
- Libraries and frameworks are widely tested against LTS versions, which reduces compatibility issues.
- Features introduced in non-LTS releases are only available once they reach the next LTS.

## Examples

### Good: Toolchain pinned to the latest LTS

```groovy
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}
```

### Bad: Toolchain pinned to a non-LTS release

```groovy
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(27)
    }
}
```

## Real world examples

- [order-service/build.gradle](../../../order-service/build.gradle): the toolchain of a microservice.
- [shared-kernel/build.gradle](../../../shared-kernel/build.gradle): the toolchain of the shared kernel.
- [order-service/Dockerfile](../../../order-service/Dockerfile): the build and runtime images on the same LTS version.

## Related ADRs

- [ADR-0006: Java 25 for Java microservices](0006-java-25.md)

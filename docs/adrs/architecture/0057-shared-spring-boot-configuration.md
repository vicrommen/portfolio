# ADR-0057: Shared Spring Boot configuration

## Status

Accepted

## Context

The Spring Boot microservices need the same framework configuration (for example, the `Clock` bean of [ADR-0032](0032-time-in-the-domain.md) or the API error handlers of [ADR-0046](../infrastructure/api/rest/0046-api-error-responses.md)). Copying it into each microservice lets it drift apart, but the production code of the shared kernel has no third-party dependencies ([ADR-0017](0017-shared-kernel.md)), and not every microservice uses the same libraries.

## Decision

- Framework configuration shared by the Spring Boot microservices lives in a separate `spring` feature of the shared kernel (`src/spring`), published as its own variant like the architecture fixtures.
- It holds Spring Boot auto-configurations, registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so a microservice gets them by requiring the feature, without scanning the shared kernel packages.
- Each bean is `@ConditionalOnMissingBean`, so a microservice can still declare its own.
- Libraries that only some microservices use (for example, Spring MVC) are compile-only dependencies of the feature, and their auto-configurations are guarded by `@ConditionalOnClass`, so the feature adds no library to a microservice.

## Consequences

- A microservice gets the shared configuration with one dependency and no code.
- The production code of the shared kernel keeps no dependency on Spring.
- A microservice that lacks a library silently gets no configuration for it.

## Examples

### Good: A microservice requires the feature

```groovy
implementation(libs.shared.kernel) {
    capabilities {
        requireFeature('spring')
    }
}
```

### Bad: Scanning the shared kernel packages

```java
@SpringBootApplication(scanBasePackages = {"com.vromero.portfolio.order_service", "com.vromero.portfolio.shared_kernel"})
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/time/ClockAutoConfiguration.java](../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/time/ClockAutoConfiguration.java): a bean every microservice gets, replaceable by its own.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiRestAutoConfiguration.java](../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiRestAutoConfiguration.java): configuration registered only when its libraries are present.
- [shared-kernel/src/spring/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../shared-kernel/src/spring/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): the registration of the auto-configurations.
- [shared-kernel/build.gradle](../../../shared-kernel/build.gradle): the feature and its compile-only dependencies.

## Related ADRs

- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0058: Shared kernel library versions](0058-shared-kernel-library-versions.md)
- [ADR-0032: Time in the domain](0032-time-in-the-domain.md)
- [ADR-0046: API error responses](../infrastructure/api/rest/0046-api-error-responses.md)

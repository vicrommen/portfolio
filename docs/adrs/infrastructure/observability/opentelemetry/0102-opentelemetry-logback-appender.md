# ADR-0102: OpenTelemetry Logback appender

## Status

Accepted

## Context

The microservices write their logs with SLF4J and Logback, the default of Spring Boot ([ADR-0101](../../../architecture/application/0101-use-case-logs.md)). Spring Boot exports logs through OTLP ([ADR-0098](0098-telemetry-export.md)) only when something sends them to its OpenTelemetry SDK, and it brings nothing that does it for Logback. The only library that does it, without changing the code that logs, is the OpenTelemetry appender of Logback (`opentelemetry-logback-appender-1.0`), which is only published as an alpha version. Declaring it in a `logback-spring.xml` of each microservice replaces the logging configuration of Spring Boot, and repeats the same file in every microservice.

## Decision

- Logs are sent to OpenTelemetry by the OpenTelemetry appender of Logback, installed by `OpenTelemetryLogbackAppenderInstaller`, in the `spring` feature of the shared kernel ([ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)): the microservices have no `logback-spring.xml` for it, and their code logs with SLF4J as usual.
- When the application starts, it adds the appender `OPENTELEMETRY` to the root logger, next to the appenders of Spring Boot, and gives it the OpenTelemetry SDK of Spring Boot, which exports the logs like the traces and metrics. If the root logger already has the appender, it is kept and only receives the SDK.
- `OpenTelemetryLoggingAutoConfiguration` creates it only when the microservice has Logback, the OpenTelemetry API and the appender, and Spring Boot has created its `OpenTelemetry` bean. A microservice gets it by adding the appender as a `runtimeOnly` dependency.
- The alpha version of the appender is accepted: its version is declared once in the version catalog of each microservice, preferred by the shared kernel ([ADR-0058](../../../architecture/0058-shared-kernel-library-versions.md)), and upgraded with the OpenTelemetry instrumentation.
- The installer is unit tested in the shared kernel, with an in-memory exporter of the OpenTelemetry SDK.

## Consequences

- Every log of the application is exported, with the trace id and the span id of the request that wrote it, so the logs of a trace are found from the trace, and a trace from a log.
- The console output of Spring Boot is unchanged.
- Logs written before the SDK is installed, during the start of the application, are not exported.
- An alpha library may change its API between versions; only the installer uses it.

## Examples

### Good: A microservice gets it with one dependency

```groovy
implementation libs.spring.boot.starter.opentelemetry
runtimeOnly libs.opentelemetry.logback.appender
```

### Bad: A logback-spring.xml in every microservice

```xml
<configuration>
    <appender name="OPENTELEMETRY" class="io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender"/>
    <root level="INFO">
        <appender-ref ref="OPENTELEMETRY"/>   <!-- replaces the configuration of Spring Boot -->
    </root>
</configuration>
```

### Bad: Logs sent through the OpenTelemetry API

```java
GlobalOpenTelemetry.get().getLogsBridge().get("orders").logRecordBuilder().setBody("Order placed").emit();   // instead of SLF4J
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/opentelemetry/OpenTelemetryLogbackAppenderInstaller.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/opentelemetry/OpenTelemetryLogbackAppenderInstaller.java): the installer.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/opentelemetry/OpenTelemetryLoggingAutoConfiguration.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/opentelemetry/OpenTelemetryLoggingAutoConfiguration.java): created only with its libraries and the SDK.
- [order-service/build.gradle](../../../../../order-service/build.gradle): the appender as a runtime dependency.

## Related ADRs

- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0058: Shared kernel library versions](../../../architecture/0058-shared-kernel-library-versions.md)
- [ADR-0098: Telemetry export](0098-telemetry-export.md)
- [ADR-0101: Use case logs](../../../architecture/application/0101-use-case-logs.md)

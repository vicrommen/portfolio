# ADR-0098: Telemetry export

## Status

Accepted

## Context

Every microservice must send its traces, metrics and logs to the OpenTelemetry Collector ([ADR-0097](0097-opentelemetry-collector-for-development.md)), and continue the traces that its clients start. Where the telemetry goes depends on the environment, like the issuer of the access tokens, and an environment without a Collector (for example, the Testcontainers environment of [ADR-0012](../../0012-local-development-with-testcontainers.md)) must not try to reach one. Spring Boot creates the exporters of traces and logs only once an OTLP endpoint is set, but exports metrics to `localhost:4318` by default.

## Decision

- Each Spring Boot microservice exports its telemetry with `spring-boot-starter-opentelemetry` and Actuator, configured by the auto-configuration of Spring Boot: the microservices write no code to export it.
- Telemetry is sent with OTLP over HTTP/protobuf, the default of Spring Boot.
- `application.yaml` sets no address, and exports nothing:
  - Traces and logs are exported only when the environment sets the common endpoint, `management.opentelemetry.otlp.endpoint`. Spring Boot appends `/v1/traces` and `/v1/logs` to it.
  - Metrics are disabled (`management.otlp.metrics.export.enabled: false`), and the environment enables them with their own URL (`management.otlp.metrics.export.url`), which the common endpoint does not cover.
- The Compose environment ([ADR-0009](../../docker/0009-root-compose-development-environment.md)) sets them with environment variables, pointing at the Collector, and samples every trace (`management.tracing.sampling.probability=1.0`). Elsewhere, the default probability of Spring Boot (`0.1`) applies, until an environment that needs another one sets it.
- The name of the service in the telemetry (`service.name`) is `spring.application.name`: it is not configured apart.
- Incoming requests continue the trace of their client through the W3C Trace Context headers (`traceparent`, `tracestate`), with the default propagator: no configuration.

## Consequences

- A microservice exports its telemetry with two dependencies and no code.
- An environment chooses where the telemetry goes, and whether it is exported at all, without changing the microservice.
- `bootTestRun` and the test suites export nothing and never wait for a Collector.
- Every request is traced in Compose; with the default probability, only one trace in ten is kept.
- A client that sends `traceparent` sees its request in the same trace as its own spans.

## Examples

### Good: No address in the application, metrics disabled

```yaml
management:
  otlp:
    metrics:
      export:
        enabled: false
```

### Good: The environment sets where the telemetry goes

```yaml
    environment:
      - 'MANAGEMENT_OPENTELEMETRY_OTLP_ENDPOINT=http://otel-collector:4318'
      - 'MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED=true'
      - 'MANAGEMENT_OTLP_METRICS_EXPORT_URL=http://otel-collector:4318/v1/metrics'
      - 'MANAGEMENT_TRACING_SAMPLING_PROBABILITY=1.0'
```

### Bad: The address of the Collector in the application

```yaml
management:
  opentelemetry:
    otlp:
      endpoint: http://otel-collector:4318   # every environment, the tests included, tries to reach it
```

### Bad: Metrics left on their default

```yaml
management:
  opentelemetry:
    otlp:
      endpoint: ${OTLP_ENDPOINT:}
# metrics are not covered by the common endpoint: they are sent to localhost:4318, and fail
```

### Bad: The name of the service configured twice

```yaml
management:
  opentelemetry:
    resource-attributes:
      service.name: orders   # differs from spring.application.name
```

## Real world examples

- [order-service/src/main/resources/application.yaml](../../../../../order-service/src/main/resources/application.yaml): no address, metrics disabled.
- [compose.yaml](../../../../../compose.yaml): the environment variables of the microservice.
- [order-service/build.gradle](../../../../../order-service/build.gradle): the starter and Actuator.

## Related ADRs

- [ADR-0009: Root Compose development environment](../../docker/0009-root-compose-development-environment.md)
- [ADR-0012: Local development with Testcontainers](../../0012-local-development-with-testcontainers.md)
- [ADR-0097: OpenTelemetry Collector for development](0097-opentelemetry-collector-for-development.md)

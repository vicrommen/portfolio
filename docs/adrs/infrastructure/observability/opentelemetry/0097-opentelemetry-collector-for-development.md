# ADR-0097: OpenTelemetry Collector for development

## Status

Accepted

## Context

The microservices produce traces, metrics and logs in the OpenTelemetry format (OTLP). Sending them straight to each backend ties every microservice to the backends chosen, and to their addresses and credentials. No backend is connected yet, but the telemetry must already be visible, to check what each microservice sends. The Collector image is built `FROM scratch`: it has no shell to run a healthcheck.

## Decision

- The Compose development environment ([ADR-0009](../../docker/0009-root-compose-development-environment.md)) runs a single OpenTelemetry Collector, the service `otel-collector`, that receives the telemetry of every microservice. Microservices only know its address, never the address of a backend.
- The image is `otel/opentelemetry-collector-contrib`, with its newest exact version: it publishes no floating tag ([ADR-0010](../../docker/0010-pinned-container-image-versions.md)).
- Its configuration is kept as code in `otel-collector/config.yaml`, mounted read-only.
- It receives OTLP over gRPC (`4317`) and over HTTP/protobuf (`4318`), and reports its health with the `health_check` extension (`13133`). Every endpoint listens on `0.0.0.0`: the default, `localhost`, is not reachable from outside the container.
- It has one pipeline per signal: `traces`, `metrics` and `logs`.
- `memory_limiter` is the first processor of every pipeline, so the Collector refuses data before it runs out of memory. There is no `batch` processor: it is deprecated in favour of the batching of each exporter (`sending_queue`), configured with the exporters of the backends once they are connected.
- While no backend is connected, every pipeline exports only to `debug`, with `normal` verbosity: one line per span, data point and log record, read with `docker compose logs otel-collector`.
- It declares no healthcheck, since its image has no shell, and the microservices wait for it with `condition: service_started` (exception of [ADR-0009](../../docker/0009-root-compose-development-environment.md)).
- There is no Collector in the Testcontainers environment of a microservice (`bootTestRun`, [ADR-0012](../../0012-local-development-with-testcontainers.md)): there the microservice exports nothing.

## Consequences

- Connecting a backend changes the Collector configuration only, not the microservices.
- The telemetry of every microservice is visible in one place from the start, without any backend.
- A microservice that starts before the Collector is ready loses nothing that matters: it exports again on its next attempt.
- The exact version receives no patches on its own and is upgraded by hand.
- Telemetry is not visible during `bootTestRun`: it is checked in the Compose environment.

## Examples

### Good: One pipeline per signal, limited in memory

```yaml
service:
  extensions: [health_check]
  pipelines:
    traces:
      receivers: [otlp]
      processors: [memory_limiter]
      exporters: [debug]
    metrics:
      receivers: [otlp]
      processors: [memory_limiter]
      exporters: [debug]
    logs:
      receivers: [otlp]
      processors: [memory_limiter]
      exporters: [debug]
```

### Good: The Collector in Compose, with its configuration read-only

```yaml
  otel-collector:
    image: 'otel/opentelemetry-collector-contrib:0.167.0'
    volumes:
      - './otel-collector/config.yaml:/etc/otelcol-contrib/config.yaml:ro'
    ports:
      - '4317:4317'
      - '4318:4318'
      - '13133:13133'
```

### Bad: An endpoint left on its default

```yaml
receivers:
  otlp:
    protocols:
      http: {}   # listens on localhost: the microservices cannot reach it
```

### Bad: The deprecated batch processor

```yaml
processors:
  batch: {}   # deprecated: batching belongs to each exporter
```

### Bad: A microservice that exports to a backend

```yaml
      - 'MANAGEMENT_OPENTELEMETRY_OTLP_ENDPOINT=http://tempo:4318'   # bypasses the Collector
```

## Real world examples

- [otel-collector/config.yaml](../../../../../otel-collector/config.yaml): the receivers, the processor, the exporter and the pipelines.
- [compose.yaml](../../../../../compose.yaml): the Collector, without a healthcheck, and the microservice that depends on it.

## Related ADRs

- [ADR-0009: Root Compose development environment](../../docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](../../docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../../0012-local-development-with-testcontainers.md)

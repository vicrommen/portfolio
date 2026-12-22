# ADR-0092: Outbox message format

## Status

Accepted

## Context

A row of the outbox holds an integration event with its type and payload ([ADR-0080](../../database/0080-outbox-table.md), [ADR-0083](../0083-integration-event-payloads.md)). The outbox event router of Debezium turns it into a Kafka message. By default, the message carries the schema of Kafka Connect around the payload, headers of Debezium that consumers do not need, and leaves out the members of the payload that are `null`, which the payloads must send ([ADR-0083](../0083-integration-event-payloads.md)). A trace that crosses microservices continues in a consumer only if the message carries the trace context of the use case that published it, which the outbox stores ([ADR-0080](../../database/0080-outbox-table.md)).

## Decision

- The outbox connector transforms each row with the `EventRouter`:
  - Topic: `route.by.field=aggregate_type`, with `route.topic.replacement=<microservice>.${routedByValue}.events` ([ADR-0086](../kafka/0086-topic-naming.md)).
  - Key: `aggregate_id`, as plain text (`StringConverter`), so the events of an aggregate go to the same partition, in order.
  - Value: the payload as plain JSON (`table.expand.json.payload=true`, `JsonConverter` with `schemas.enable=false`), with its `null` members (`table.json.payload.null.behavior=optional_bytes`).
  - Headers: `id` (the id of the event), `eventType` (the type), `occurredAt`, and the trace context in the W3C Trace Context format, `traceparent` and `tracestate`, with the names that OpenTelemetry propagators read (`table.fields.additional.placement=type:header:eventType,occurred_at:header:occurredAt,trace_parent:header:traceparent,trace_state:header:tracestate`). No other header: `extended.headers.enabled=false`.
  - A column of the trace context that is `NULL` is sent as a header with a null value: `tracestate` when the trace has no vendor data, and both outside a trace.

## Consequences

- Consumers read plain JSON, the same as the payload stored in the outbox.
- A consumer discards duplicates by the `id` header, and chooses how to read the payload by `eventType`, without parsing it.
- The order of the events of an aggregate is kept within its partition.
- A consumer with OpenTelemetry continues the trace of the request that changed the aggregate, by reading the headers with its usual propagator.

## Examples

### Good: The message of an event

```text
key:     70892977-35f2-4769-8a45-0c7dc98ff618
headers: id=b8eb2460-..., eventType=order.shipping-address-changed.v1, occurredAt=2026-12-19T10:20:08.389218Z,
         traceparent=00-5af7651916cd43dd8448eb211c80319c-6dd39d951c22115b-01, tracestate=null
value:   {"orderId":"70892977-...","shippingAddress":{"line1":"Gran Via 2","line2":null,"region":null,...},...}
```

### Bad: The trace context in headers of its own names

```json
"transforms.outbox.table.fields.additional.placement": "...,trace_parent:header:traceParent"
// a consumer's propagator only reads traceparent, so its trace starts again
```

### Bad: The payload inside the schema of Kafka Connect

```json
{"schema": {"type": "struct", "fields": [...]}, "payload": {"orderId": "..."}}
```

### Bad: Null members left out

```json
"transforms.outbox.table.expand.json.payload": "true"
// without table.json.payload.null.behavior: line2 and region disappear from the address
```

## Real world examples

- [order-service/debezium/order-service-outbox.json](../../../../../order-service/debezium/order-service-outbox.json): the router, the converters and the headers.

## Related ADRs

- [ADR-0080: Outbox table](../../database/0080-outbox-table.md)
- [ADR-0082: Integration event types](../0082-integration-event-types.md)
- [ADR-0083: Integration event payloads](../0083-integration-event-payloads.md)
- [ADR-0086: Topic naming](../kafka/0086-topic-naming.md)
- [ADR-0091: Outbox capture](0091-outbox-capture.md)

# ADR-0092: Outbox message format

## Status

Accepted

## Context

A row of the outbox holds an integration event with its type and payload ([ADR-0080](../../database/0080-outbox-table.md), [ADR-0083](../0083-integration-event-payloads.md)). The outbox event router of Debezium turns it into a Kafka message. By default, the message carries the schema of Kafka Connect around the payload, headers of Debezium that consumers do not need, and leaves out the members of the payload that are `null`, which the payloads must send ([ADR-0083](../0083-integration-event-payloads.md)).

## Decision

- The outbox connector transforms each row with the `EventRouter`:
  - Topic: `route.by.field=aggregate_type`, with `route.topic.replacement=<microservice>.${routedByValue}.events` ([ADR-0086](../kafka/0086-topic-naming.md)).
  - Key: `aggregate_id`, as plain text (`StringConverter`), so the events of an aggregate go to the same partition, in order.
  - Value: the payload as plain JSON (`table.expand.json.payload=true`, `JsonConverter` with `schemas.enable=false`), with its `null` members (`table.json.payload.null.behavior=optional_bytes`).
  - Headers: `id` (the id of the event), `eventType` (the type) and `occurredAt`. No other header: `extended.headers.enabled=false`.

## Consequences

- Consumers read plain JSON, the same as the payload stored in the outbox.
- A consumer discards duplicates by the `id` header, and chooses how to read the payload by `eventType`, without parsing it.
- The order of the events of an aggregate is kept within its partition.

## Examples

### Good: The message of an event

```text
key:     70892977-35f2-4769-8a45-0c7dc98ff618
headers: id=b8eb2460-..., eventType=order.shipping-address-changed.v1, occurredAt=2026-12-19T10:20:08.389218Z
value:   {"orderId":"70892977-...","shippingAddress":{"line1":"Gran Via 2","line2":null,"region":null,...},...}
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

- [order-service/debezium/order-service-outbox.json](../../../../../order-service/debezium/order-service-outbox.json): the router and the converters.

## Related ADRs

- [ADR-0080: Outbox table](../../database/0080-outbox-table.md)
- [ADR-0082: Integration event types](../0082-integration-event-types.md)
- [ADR-0083: Integration event payloads](../0083-integration-event-payloads.md)
- [ADR-0086: Topic naming](../kafka/0086-topic-naming.md)
- [ADR-0091: Outbox capture](0091-outbox-capture.md)

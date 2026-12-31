# ADR-0091: Outbox capture

## Status

Accepted

## Context

Debezium publishes the outbox of each microservice by reading the write-ahead log of its database ([ADR-0078](../../../architecture/0078-transactional-outbox.md)). PostgreSQL keeps the log from the last position a replication slot has confirmed, and Debezium only confirms a position when it publishes a message: if the outbox does not change while the database still writes, the log grows. Rows of the outbox are never deleted, so the table can be read again when the position is lost.

## Decision

- Each microservice has one Debezium PostgreSQL connector for its outbox, `<microservice>-outbox`, with one task, the `pgoutput` plugin and its own replication slot (`<microservice>_outbox`, in snake_case).
- It reads the outbox only: `table.include.list` is `outbox_events`, and also `outbox_replies` in a microservice that receives commands ([ADR-0126](../0126-command-bindings.md)), and it uses the publication of the outbox migration ([ADR-0080](../../database/0080-outbox-table.md)) with `publication.autocreate.mode=disabled`.
- `topic.prefix` is the name of the microservice.
- `snapshot.mode=when_needed`: the connector reads the whole outbox on its first start, and again when its stored position is no longer in the log; otherwise it continues from its position.
- `heartbeat.interval.ms=10000`: the connector publishes a heartbeat every 10 seconds, so it confirms its position even when the outbox does not change. Its topic, `__debezium-heartbeat.<microservice>`, is declared with the other topics of the microservice ([ADR-0087](../kafka/0087-topic-declarations.md)), with one partition and a short retention.

## Consequences

- Every event stored in the outbox is published, including those stored before the connector existed.
- Reading the table again publishes every event again: consumers discard duplicates by the id of the event.
- The log of the database does not grow because the outbox is quiet.
- The rows of both tables are published in the order in which they were stored, so one that cannot be sent holds the ones behind it, whatever their table.
- Without its heartbeat topic, the connector keeps retrying to publish its heartbeat, and the events wait behind it while the connector stays `RUNNING`.

## Examples

### Good: The outbox only, through its publication, with a heartbeat

```json
"slot.name": "order_service_outbox",
"publication.name": "outbox_publication",
"publication.autocreate.mode": "disabled",
"table.include.list": "public.outbox_events",
"snapshot.mode": "when_needed",
"heartbeat.interval.ms": "10000"
```

### Bad: Events stored before the connector are lost

```json
"snapshot.mode": "no_data"   // only changes after the first start are published
```

### Bad: A heartbeat without its topic

```json
"heartbeat.interval.ms": "10000"   // and no __debezium-heartbeat.order-service declared: nothing is published
```

## Real world examples

- [order-service/debezium/order-service-outbox.json](../../../../../order-service/debezium/order-service-outbox.json): the connector.
- [inventory-service/debezium/inventory-service-outbox.json](../../../../../inventory-service/debezium/inventory-service-outbox.json): a connector of events and replies.
- [order-service/kafka/topics/__debezium-heartbeat.order-service.properties](../../../../../order-service/kafka/topics/__debezium-heartbeat.order-service.properties): its heartbeat topic.

## Related ADRs

- [ADR-0078: Transactional outbox](../../../architecture/0078-transactional-outbox.md)
- [ADR-0080: Outbox table](../../database/0080-outbox-table.md)
- [ADR-0087: Topic declarations](../kafka/0087-topic-declarations.md)
- [ADR-0092: Outbox message format](0092-outbox-message-format.md)
- [ADR-0093: Debezium database user](0093-debezium-database-user.md)

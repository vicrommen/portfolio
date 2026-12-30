# ADR-0080: Outbox table

## Status

Accepted

## Context

The events of a microservice are stored in an outbox table, in the same transaction as the change that emitted them ([ADR-0078](../../architecture/0078-transactional-outbox.md)). Every microservice that publishes events needs the same table, entity and publisher, and Debezium reads the table with its outbox event router, which expects certain concepts in it (the event id, the aggregate type that routes to a topic, the aggregate id used as the message key, the event type and the payload). Debezium receives the changes of the table through a publication of logical replication, which only the owner of the table (or a superuser) can create.

## Decision

- The outbox lives in the `outbox-events` feature of the shared kernel (`src/outboxEvents`), published as its own variant like the `spring` feature ([ADR-0057](../../architecture/0057-shared-spring-boot-configuration.md)). A microservice that publishes events requires the feature and includes its migration ([ADR-0079](0079-shared-kernel-migrations.md)).
- The table is `outbox_events`, with the concepts of the outbox event router: `id` (UUID, the id of the event), `aggregate_type`, `aggregate_id` (UUID), `type`, `payload` (`JSONB`) and `occurred_at` (the `occurredAt` of the domain event). Rows are only inserted, never updated or deleted ([ADR-0078](../../architecture/0078-transactional-outbox.md)): no version, no index.
- It also stores the trace context of the use case that published the event, in the W3C Trace Context format, so the trace continues in the services that consume it: `trace_parent` (`VARCHAR(55)`, the `traceparent` of the span) and `trace_state` (`VARCHAR(512)`, its `tracestate`). Both are `NULL` when the event is published outside a trace, and `trace_state` also when the trace has no vendor data. Debezium sends them as headers ([ADR-0092](../messaging/debezium/0092-outbox-message-format.md)).
- The publisher reads the trace context from the current OpenTelemetry span, through a `TraceContextSource`: the mappers of the microservices never set it ([ADR-0081](../messaging/0081-outbox-event-mappers.md)).
- The same migration creates the publication `outbox_publication`, with the outbox as its only table, so a microservice never has the table without its publication. It is created by the owner of the table, so Debezium does not need to own it, and only the outbox leaves the database through logical replication.
- `OutboxEventEntity` is its JPA entity. It is public, unlike the entities of the aggregates ([ADR-0037](0037-persistence-mappers.md)), because the mappers of each microservice build it ([ADR-0081](../messaging/0081-outbox-event-mappers.md)). Its id is generated when it is built, with `Uuid.generate()` ([ADR-0018](../../architecture/0018-identifiers.md)). It implements `Persistable` and is always new, so Spring Data inserts it directly instead of looking it up by its id first.
- `OutboxEventJpaRepository` and `PostgreSqlEventPublisher`, the adapter of `EventPublisher`, are package-private ([ADR-0041](0041-spring-data-repositories.md)).
- `OutboxEventsAutoConfiguration` registers the package of the outbox for JPA entities and Spring Data repositories (`@AutoConfigurationPackage`), so a microservice gets them without scanning the shared kernel, and creates the publisher once the microservice defines a mapper, decorated with the observers of the published events ([ADR-0078](../../architecture/0078-transactional-outbox.md)). `EventPublisherObserversAutoConfiguration` adds the observers of the shared kernel: the counter `outbox.events`, tagged with the simple name of the domain event (`event`, for example `OrderPlaced`), when the microservice has a Micrometer meter registry.
- JPA, Hibernate and Spring Data are compile-only dependencies of the feature: the microservices that require it already have them. So are the OpenTelemetry API and Micrometer, guarded by `@ConditionalOnClass`: without them, events are stored without a trace context and are not counted.

## Consequences

- A microservice gets the outbox with one dependency, one Flyway location and its mappers.
- Debezium can route and key the events by configuring only the names of the columns.
- Every insertion is a single `INSERT`.
- Debezium only needs to read the table and to use logical replication; changes of the other tables are never sent to it.
- Logical replication also requires `wal_level=logical`, a setting of the server that the migration cannot apply. Without it, the publication is created with a warning and nothing is published, so tests run against servers with the default setting.
- The entity is part of the public API of the feature, so a microservice that compiles against it also needs Spring Data on its compile classpath.
- A trace that crosses microservices is followed from the request that changed the aggregate to the consumers of its event, without any code in the use cases or the mappers.

## Examples

### Good: A microservice requires the feature

```groovy
implementation(libs.shared.kernel) {
    capabilities {
        requireFeature('outbox-events')
    }
}
```

### Good: The publication created with the table, with the outbox only

```sql
CREATE TABLE outbox_events (...);

CREATE PUBLICATION outbox_publication FOR TABLE outbox_events;
```

### Good: The trace context added by a later migration

```sql
ALTER TABLE outbox_events
    ADD COLUMN trace_parent VARCHAR(55),
    ADD COLUMN trace_state VARCHAR(512);
```

### Bad: A mapper that sets the trace context

```java
OutboxEventEntity entity = new OutboxEventEntity(...);
entity.setTraceParent(Span.current()...);   // the publisher sets it for every event: its setter is package-private
```

### Bad: A publication of every table

```sql
CREATE PUBLICATION outbox_publication FOR ALL TABLES;   -- the aggregates leave the database too, and it requires a superuser
```

### Bad: A version on an entity that is never updated

```java
@Version
private Long version;   // a row of the outbox is never updated, and a new one would be merged by its id
```

### Bad: Scanning the shared kernel to find the entity

```java
@EntityScan(basePackages = {"com.vromero.portfolio.order_service", "com.vromero.portfolio.shared_kernel"})
```

## Real world examples

- [shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql](../../../../shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql): the table and its publication.
- [shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261222_0714__add_trace_context_to_outbox_events.sql](../../../../shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261222_0714__add_trace_context_to_outbox_events.sql): the columns of the trace context.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/W3cTraceContextSource.java](../../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/W3cTraceContextSource.java): the trace context of the current span.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/EventPublisherObserversAutoConfiguration.java](../../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/EventPublisherObserversAutoConfiguration.java): the counter of the published events.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/OutboxEventEntity.java](../../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/OutboxEventEntity.java): the entity, always new.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/OutboxEventsAutoConfiguration.java](../../../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/OutboxEventsAutoConfiguration.java): the registration of the package and the publisher.
- [shared-kernel/build.gradle](../../../../shared-kernel/build.gradle): the feature and its compile-only dependencies.

## Related ADRs

- [ADR-0018: Identifiers](../../architecture/0018-identifiers.md)
- [ADR-0037: Persistence mappers](0037-persistence-mappers.md)
- [ADR-0041: Spring Data repositories](0041-spring-data-repositories.md)
- [ADR-0057: Shared Spring Boot configuration](../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0078: Transactional outbox](../../architecture/0078-transactional-outbox.md)
- [ADR-0079: Shared kernel migrations](0079-shared-kernel-migrations.md)
- [ADR-0081: Outbox event mappers](../messaging/0081-outbox-event-mappers.md)
- [ADR-0091: Outbox capture](../messaging/debezium/0091-outbox-capture.md)
- [ADR-0092: Outbox message format](../messaging/debezium/0092-outbox-message-format.md)
- [ADR-0093: Debezium database user](../messaging/debezium/0093-debezium-database-user.md)

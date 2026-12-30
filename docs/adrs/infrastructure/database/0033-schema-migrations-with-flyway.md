# ADR-0033: Schema migrations with Flyway

## Status

Accepted

## Context

The database schema of each microservice changes as the code changes, and every environment (local, tests, Compose, production) must end up with the same schema. If Hibernate generates or updates the schema from the entities, the changes are not reviewed, cannot transform existing data and may differ between environments. If applied migrations are edited, environments that already ran them keep the old version and drift apart, and Flyway refuses to start because the checksum of the migration no longer matches its history. That damage is permanent only once a version has been released to production: until then, the environments that ran a migration are development ones (local, tests, Compose), which can be recreated, and keeping a feature in a single migration (for example, a table and the publication that replicates it) is worth more than a history of corrections that never reached production.

## Decision

- The schema of every relational database is changed only through [Flyway](https://www.red-gate.com/products/flyway/) migrations, written in SQL, in `src/main/resources/db/migration` of the microservice, or in a feature of the shared kernel that the microservice includes ([ADR-0079](0079-shared-kernel-migrations.md)).
- Hibernate never creates or changes the schema: `spring.jpa.hibernate.ddl-auto` is `validate`, so the application does not start if an entity does not match the schema.
- A migration included in a version released to production is never modified. Any correction is a new migration.
- A migration not yet released to production can be modified, even if it has been merged into `main`, so that each change of the schema stays in one migration. The development databases that already applied it are recreated (for example, `docker compose down -v`).
- Migrations are named as defined in [ADR-0034](0034-migration-naming.md).

## Consequences

- Every schema change is a reviewed SQL file, applied in the same order in every environment.
- Migrations can transform existing data, not only the structure.
- A mismatch between entities and schema is detected at startup, including in integration tests.
- Schema changes require writing SQL by hand, also for changes Hibernate could infer.
- A mistake in a released migration stays in the history and is fixed by a later one.
- Until it is released, a migration can be corrected in place, at the cost of recreating the development databases that applied it.

## Examples

### Good: A change to the schema in a new migration

```sql
-- V20261210_0915__add_order_notes.sql
ALTER TABLE orders ADD COLUMN notes VARCHAR(500);
```

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
```

### Bad: Hibernate changes the schema

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: update
```

### Good: Completing a migration that has not been released yet

```sql
-- V20261218_1040__create_outbox_events.sql, merged into main but not released to production
CREATE TABLE outbox_events (...);

CREATE PUBLICATION outbox_publication FOR TABLE outbox_events;   -- added to the same migration
```

### Bad: Editing a migration that has already been released

```sql
-- V20261206_1430__create_orders.sql, already applied in production
CREATE TABLE orders (
    id    UUID PRIMARY KEY,
    notes VARCHAR(500) -- added afterwards: environments that ran it never get the column
);
```

## Real world examples

- [order-service/src/main/resources/db/migration/V20261206_1340__create_orders.sql](../../../../order-service/src/main/resources/db/migration/V20261206_1340__create_orders.sql): the first migration of a microservice.
- [order-service/src/main/resources/application.yaml](../../../../order-service/src/main/resources/application.yaml): `ddl-auto: validate`.
- [shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql](../../../../shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql): a migration completed with its publication before being released.

## Related ADRs

- [ADR-0007: Database per microservice](../../architecture/0007-database-per-microservice.md)
- [ADR-0012: Local development with Testcontainers](../0012-local-development-with-testcontainers.md)
- [ADR-0034: Migration naming](0034-migration-naming.md)
- [ADR-0079: Shared kernel migrations](0079-shared-kernel-migrations.md)

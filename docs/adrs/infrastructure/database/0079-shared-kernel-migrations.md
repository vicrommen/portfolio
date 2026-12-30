# ADR-0079: Shared kernel migrations

## Status

Accepted

## Context

Some tables are the same in every microservice that needs them, such as the outbox table ([ADR-0080](0080-outbox-table.md)), and belong with the shared kernel code that uses them. Each microservice owns its database and changes it only through its Flyway migrations ([ADR-0033](0033-schema-migrations-with-flyway.md)). If the shared kernel put its migrations in `db/migration`, Flyway would find them in every microservice that has the jar on its classpath, whether it needs the table or not.

## Decision

- A feature of the shared kernel that needs a table ships its migrations in its resources, in `db/shared-kernel/<feature>/` (for example, `db/shared-kernel/outbox-events/`), never in `db/migration`.
- A microservice that uses the feature adds that folder to its Flyway locations, next to its own migrations. Setting the locations replaces the default, so `classpath:db/migration` is listed too.
- The migrations of the shared kernel are applied to the database of each microservice and recorded in its own history (`flyway_schema_history`), in version order with its own migrations.
- They follow the naming of [ADR-0034](0034-migration-naming.md). Before merging a migration of the shared kernel, it is renamed with the current time if any microservice already has a more recent one, so that it is never older than the last migration applied by a microservice.

## Consequences

- A microservice gets the table only when it asks for it, and the shared kernel keeps the table with the code that uses it.
- The migration is written once and applied the same way in every microservice.
- A migration of the shared kernel affects every microservice that includes it, and is checked against the latest migrations of all of them before merging, by hand until the pipeline checks it.

## Examples

### Good: The microservice includes the migrations of the feature

```yaml
spring:
  flyway:
    locations: classpath:db/migration,classpath:db/shared-kernel/outbox-events
```

```text
shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql
```

### Bad: A migration of the shared kernel in the default folder

```text
shared-kernel/src/outboxEvents/resources/db/migration/V20261218_1040__create_outbox_events.sql
# applied to every microservice that has the jar, whether it uses the outbox or not
```

### Bad: Replacing the locations without the migrations of the microservice

```yaml
spring:
  flyway:
    locations: classpath:db/shared-kernel/outbox-events   # the migrations of the microservice are no longer applied
```

## Real world examples

- [shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql](../../../../shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261218_1040__create_outbox_events.sql): a migration of a feature of the shared kernel.
- [order-service/src/main/resources/application.yaml](../../../../order-service/src/main/resources/application.yaml): a microservice that includes it.

## Related ADRs

- [ADR-0017: Shared kernel](../../architecture/0017-shared-kernel.md)
- [ADR-0033: Schema migrations with Flyway](0033-schema-migrations-with-flyway.md)
- [ADR-0034: Migration naming](0034-migration-naming.md)
- [ADR-0080: Outbox table](0080-outbox-table.md)

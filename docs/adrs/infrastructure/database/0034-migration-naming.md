# ADR-0034: Migration naming

## Status

Accepted

## Context

Flyway applies migrations in version order. With sequential versions (`V1`, `V2`, ...), two tickets developed in parallel take the same next number, and the second one to be merged collides with the first. Flyway can accept migrations older than the last applied one (`outOfOrder`), but then the order in which migrations run depends on when each environment was updated, so environments can end up applying them in different orders.

## Decision

- Migrations are named `V<yyyyMMdd_HHmm>__<description>.sql`: the moment the migration is created, in UTC, followed by two underscores and a description in lowercase snake_case. For example, `V20261206_1430__create_orders.sql`.
- Flyway reads the `_` in the version as a separator, so `20261206_1430` is version `20261206.1430` and versions sort by date and time.
- `spring.flyway.out-of-order` is `false` (the Flyway default, declared explicitly): a migration older than the last applied one is rejected.
- Before merging a branch, if `main` contains a migration more recent than one of the branch, the branch migration is renamed with the current time. This does not break [ADR-0033](0033-schema-migrations-with-flyway.md): a migration that has not been merged has not been applied in any shared environment yet.
- The migrations of the shared kernel share the history of each microservice that includes them ([ADR-0079](0079-shared-kernel-migrations.md)), so the same rule compares them with the migrations of every one of those microservices.

## Consequences

- Parallel tickets do not collide on version numbers.
- Migrations run in the same order in every environment.
- The version shows when the migration was written.
- The rename before merging is a manual rule until the CI pipeline checks it.
- Two migrations created in the same minute would collide, which is unlikely enough to accept.

## Examples

### Good: Timestamp in UTC and a snake_case description

```text
src/main/resources/db/migration/
    V20261206_1430__create_orders.sql
    V20261210_0915__add_order_notes.sql
```

### Bad: Sequential versions that collide between parallel tickets

```text
# ticket A
V2__add_order_notes.sql
# ticket B, developed at the same time
V2__add_order_index.sql
```

### Bad: Accepting migrations out of order

```yaml
spring:
  flyway:
    out-of-order: true
```

## Real world examples

- [order-service/src/main/resources/db/migration/V20261206_1340__create_orders.sql](../../../../order-service/src/main/resources/db/migration/V20261206_1340__create_orders.sql)
- [order-service/src/main/resources/application.yaml](../../../../order-service/src/main/resources/application.yaml): `out-of-order: false`.

## Related ADRs

- [ADR-0033: Schema migrations with Flyway](0033-schema-migrations-with-flyway.md)
- [ADR-0079: Shared kernel migrations](0079-shared-kernel-migrations.md)

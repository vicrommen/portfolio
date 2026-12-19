# ADR-0093: Debezium database user

## Status

Accepted

## Context

Debezium reads the outbox of a microservice through logical replication ([ADR-0091](0091-outbox-capture.md)). The publication already exists, created by the owner of the table ([ADR-0080](../../database/0080-outbox-table.md)), so Debezium needs neither to own the table nor to be a superuser. The user is created when the database is created, before Flyway creates the outbox, so a privilege on the table itself cannot be granted then.

## Decision

- The database of a microservice that publishes events runs with `wal_level=logical`, passed as an argument of the server in `compose.yaml`.
- Debezium connects with its own user, `<MICROSERVICE>_DB_DEBEZIUM_USER` and `<MICROSERVICE>_DB_DEBEZIUM_PASSWORD` in `.env` ([ADR-0011](../../docker/0011-credentials-in-environment-files.md)), never with the user of the microservice.
- The user is created by `<microservice>/postgres/init/create-debezium-user.sh`, mounted in `/docker-entrypoint-initdb.d` of the database:
  - `LOGIN REPLICATION`, and no other attribute.
  - `SELECT` on the tables that the owner of the database creates, through its default privileges, so it can read the outbox once Flyway creates it. It cannot write any table.
  - Its name and password are passed as psql variables, which quote them.

## Consequences

- Debezium can read the log and the outbox, and cannot change any data.
- It can also read the other tables with SQL, although only the outbox reaches it through the log.
- The script only runs when the database is created: a change is applied with `docker compose down -v`.

## Examples

### Good: Replication and reading, granted before the tables exist

```sql
CREATE ROLE :"debezium_user" WITH LOGIN REPLICATION PASSWORD :'debezium_password';

ALTER DEFAULT PRIVILEGES FOR ROLE :"owner" IN SCHEMA public
    GRANT SELECT ON TABLES TO :"debezium_user";
```

### Bad: Debezium with the user of the microservice

```json
"database.user": "${env:ORDER_SERVICE_DB_USER}"   // it could change every table of the microservice
```

### Bad: A superuser, so Debezium creates its own publication

```sql
CREATE ROLE debezium WITH LOGIN SUPERUSER PASSWORD '...';
```

## Real world examples

- [order-service/postgres/init/create-debezium-user.sh](../../../../../order-service/postgres/init/create-debezium-user.sh): the user.
- [compose.yaml](../../../../../compose.yaml): `wal_level=logical`, the init folder and the variables of `order-service-db`.

## Related ADRs

- [ADR-0011: Credentials in environment files](../../docker/0011-credentials-in-environment-files.md)
- [ADR-0080: Outbox table](../../database/0080-outbox-table.md)
- [ADR-0090: Credentials in connector configurations](../kafka/0090-credentials-in-connector-configurations.md)
- [ADR-0091: Outbox capture](0091-outbox-capture.md)

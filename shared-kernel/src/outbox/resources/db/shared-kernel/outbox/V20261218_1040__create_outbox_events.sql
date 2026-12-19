-- Transactional outbox: the events of a microservice, stored in the same transaction as the change of
-- the aggregate that emitted them, for Debezium to read from the WAL and publish to Kafka.
--
-- Shared by the microservices that publish events: each one adds this folder to its Flyway locations,
-- so the migration is applied in its own database and history, next to its own migrations.
--
-- The columns follow the concepts of the Debezium outbox event router, so it only needs their names:
-- - id: id of the event, for consumers to discard duplicates.
-- - aggregate_type: the kind of aggregate, which routes the event to its topic.
-- - aggregate_id: the key of the message, so the events of an aggregate keep their order.
-- - type: the type of the event, which tells consumers how to read the payload.
-- - payload: the integration event as JSON (ADR-0060), never the domain event as it is.
-- - occurred_at: when the change happened, the occurredAt of the domain event (ADR-0030).
--
-- Rows are only inserted, never updated, and Debezium does not query the table: no version, no index.
--
-- The publication tells PostgreSQL which tables to send through logical replication: only the outbox, so
-- the changes of the aggregates never leave the database. It is created here, by the owner of the table,
-- so Debezium does not need to own the table to create it: its user only needs REPLICATION and SELECT.
-- Logical replication also requires wal_level=logical, a setting of the server; without it the publication
-- is still created, with a warning, and nothing is published.

CREATE TABLE outbox_events (
    id             UUID         PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id   UUID         NOT NULL,
    type           VARCHAR(255) NOT NULL,
    payload        JSONB        NOT NULL,
    occurred_at    TIMESTAMPTZ  NOT NULL
);

CREATE PUBLICATION outbox_events_publication FOR TABLE outbox_events;

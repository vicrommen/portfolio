-- Outbox of the replies: the result of each command that a microservice processes, stored in the same
-- transaction as its changes, for Debezium to read from the WAL and publish to the topic of its issuer.
--
-- Shared by the microservices that receive commands: each one adds this folder to its Flyway locations, next to
-- those of the inbox and of the outbox of events, which creates the publication that this one joins.
--
-- - id: id of the reply, for the issuer to discard duplicates.
-- - command_id: the command that it replies to.
-- - reply_to: the topic of the replies of the issuer, taken from the command.
-- - message_key: the key of the message, the one of the command, so the replies of a process keep their order.
-- - type: the kind of command and its result, such as reserve-stock.rejected.v1.
-- - payload: the reason of a rejection as JSON, or an empty object.
-- - occurred_at: when the command was processed.
-- - trace_parent, trace_state: the trace of the command, as in outbox_events.
--
-- Rows are only inserted, never updated, and Debezium does not query the table: no version, no index.

CREATE TABLE outbox_replies (
    id           UUID         PRIMARY KEY,
    command_id   UUID         NOT NULL,
    reply_to     VARCHAR(249) NOT NULL,
    message_key  VARCHAR(255) NOT NULL,
    type         VARCHAR(255) NOT NULL,
    payload      JSONB        NOT NULL,
    occurred_at  TIMESTAMPTZ  NOT NULL,
    trace_parent VARCHAR(55),
    trace_state  VARCHAR(512)
);

ALTER PUBLICATION outbox_publication ADD TABLE outbox_replies;

-- Inbox: the messages that a microservice has already processed, each one stored in the same transaction as
-- the changes made by its processing, so that a message delivered more than once is processed only once.
--
-- Shared by the microservices that consume messages: each one adds this folder to its Flyway locations,
-- so the migration is applied in its own database and history, next to its own migrations.
--
-- - id: the id of the message, given by its producer (for example, the id of an event in its outbox).
-- - type: the kind of message, such as EVENT. The id is unique only among the messages of its type, so
--   both make up the key.
-- - processed_at: when the message was processed.
--
-- The primary key is what rejects a repeated message, also when both copies are processed at the same time:
-- the second one waits for the transaction of the first.
--
-- Rows are only inserted, never updated, and only looked up by their key: no version, no other index.

CREATE TABLE inbox_messages (
    id           UUID         NOT NULL,
    type         VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (id, type)
);

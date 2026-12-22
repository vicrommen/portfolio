-- The trace context of the use case that stored each event, in the format of the W3C Trace Context headers
-- that OpenTelemetry propagates, so the trace goes on in the services that consume the event. Debezium
-- places both columns as headers of the Kafka message (traceparent and tracestate), where the consumers
-- read the parent of their spans from.
--
-- - trace_parent: the traceparent header (version, trace id, span id and flags), 55 characters.
-- - trace_state: the tracestate header, the data of each tracing vendor; its specification allows up to
--   32 members, 512 characters are enough for every use found in practice.
--
-- Both are null when the event was stored outside any trace, or when the microservice has no tracing;
-- tracestate is also null when the trace has no vendor data, which is the usual case.

ALTER TABLE outbox_events
    ADD COLUMN trace_parent VARCHAR(55),
    ADD COLUMN trace_state  VARCHAR(512);

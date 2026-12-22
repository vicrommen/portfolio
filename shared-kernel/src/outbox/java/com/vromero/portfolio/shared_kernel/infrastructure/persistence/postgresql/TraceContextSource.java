package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

/**
 * Where the publisher of the outbox takes the trace context of the current use case from, so each event
 * carries the trace of the use case that stored it.
 */
@FunctionalInterface
interface TraceContextSource {

	/** No tracing: every event is stored without a trace context. */
	TraceContextSource NONE = () -> TraceContext.NONE;

	/** The trace context of the current span, or {@link TraceContext#NONE} outside any trace. */
	TraceContext current();

}

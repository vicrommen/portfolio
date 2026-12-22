package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

/**
 * The trace context of a use case, as the W3C Trace Context headers that OpenTelemetry propagates. Both
 * values are {@code null} outside any trace; {@code traceState} is also {@code null} when the trace has
 * no vendor data.
 *
 * @param traceParent the {@code traceparent} header: version, trace id, span id and flags
 * @param traceState the {@code tracestate} header: the data of each tracing vendor
 */
record TraceContext(String traceParent, String traceState) {

	/** No trace: the event was stored outside any trace, or the microservice has no tracing. */
	static final TraceContext NONE = new TraceContext(null, null);

}

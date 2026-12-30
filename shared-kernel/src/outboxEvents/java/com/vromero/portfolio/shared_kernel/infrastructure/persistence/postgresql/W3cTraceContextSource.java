package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.HashMap;
import java.util.Map;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;

/**
 * The trace context of the current OpenTelemetry span, written by the W3C Trace Context propagator: the
 * same {@code traceparent} and {@code tracestate} headers an instrumented client sends, whatever
 * propagation the microservice is configured with for its own requests.
 * <p>
 * Micrometer Tracing, with its bridge to OpenTelemetry, makes its spans current in the context of
 * OpenTelemetry, so the span of the use case is found here.
 */
class W3cTraceContextSource implements TraceContextSource {

	private static final String TRACE_PARENT = "traceparent";
	private static final String TRACE_STATE = "tracestate";

	@Override
	public TraceContext current() {
		Context context = Context.current();
		if (!Span.fromContext(context).getSpanContext().isValid()) {
			return TraceContext.NONE;
		}
		Map<String, String> headers = new HashMap<>();
		W3CTraceContextPropagator.getInstance().inject(context, headers, Map::put);
		return new TraceContext(headers.get(TRACE_PARENT), headers.get(TRACE_STATE));
	}

}

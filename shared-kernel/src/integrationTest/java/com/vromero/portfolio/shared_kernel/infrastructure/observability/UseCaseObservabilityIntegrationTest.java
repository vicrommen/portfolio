package com.vromero.portfolio.shared_kernel.infrastructure.observability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventReader;
import com.vromero.portfolio.shared_kernel.sample.SampleRenamedMapper;
import com.vromero.portfolio.shared_kernel.sample.application.RenameSample;

/**
 * The observability that a use case gets from the shared kernel without any code, with the
 * auto-configurations of a microservice: its timer, the counter of its events and the trace they carry.
 */
@Import({ RenameSample.class, SampleRenamedMapper.class, OutboxEventReader.class })
class UseCaseObservabilityIntegrationTest extends AbstractIntegrationTest {

	private static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";
	private static final String REQUEST_SPAN_ID = "00f067aa0ba902b7";

	@Autowired
	private RenameSample renameSample;

	@Autowired
	private MeterRegistry meterRegistry;

	@Autowired
	private OutboxEventReader outboxEventReader;

	@Test
	void recordsAUseCaseAndTheEventItPublishes() {
		// Given the executions and the events already recorded
		long executions = executions("none");
		double events = events();

		// When the use case is called
		renameSample.rename(Uuid.generate(), "renamed");

		// Then its execution is recorded without error, and its event is counted
		assertThat(executions("none")).isEqualTo(executions + 1);
		assertThat(events()).isEqualTo(events + 1);
	}

	@Test
	void recordsAFailedUseCaseWithItsError() {
		// Given the failures and the events already recorded
		long failures = executions("IllegalArgumentException");
		double events = events();

		// When the use case is called with an input it rejects
		assertThatThrownBy(() -> renameSample.rename(Uuid.generate(), null))
				.isInstanceOf(IllegalArgumentException.class);

		// Then its execution is recorded with its error, and no event is counted
		assertThat(executions("IllegalArgumentException")).isEqualTo(failures + 1);
		assertThat(events()).isEqualTo(events);
	}

	@Test
	void continuesTheTraceOfTheRequestInTheEvent() {
		// Given a request that belongs to the trace of a client
		UUID sampleId = Uuid.generate();
		SpanContext request = SpanContext.createFromRemoteParent(TRACE_ID, REQUEST_SPAN_ID, TraceFlags.getSampled(),
				TraceState.getDefault());

		// When the use case is called inside it
		try (Scope scope = Context.root().with(Span.wrap(request)).makeCurrent()) {
			renameSample.rename(sampleId, "renamed");
		}

		// Then its event carries that trace, with a span of the use case instead of the one of the request
		String traceParent = outboxEventReader.findByAggregateId(sampleId).getFirst().getTraceParent();
		assertThat(traceParent).matches("00-" + TRACE_ID + "-[0-9a-f]{16}-01").doesNotContain(REQUEST_SPAN_ID);
	}

	/** The executions of the use case recorded so far with that error, {@code none} if they succeeded. */
	private long executions(String error) {
		Timer timer = meterRegistry.find("use.case").tag("use.case.name", "RenameSample").tag("error", error).timer();
		return timer == null ? 0 : timer.count();
	}

	/** The events of the use case counted so far. */
	private double events() {
		Counter counter = meterRegistry.find("outbox.events").tag("event", "SampleRenamed").counter();
		return counter == null ? 0 : counter.count();
	}

}

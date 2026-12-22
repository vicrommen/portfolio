package com.vromero.portfolio.shared_kernel.utils.assertions.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

/**
 * Reusable assertions for the events stored in the outbox ({@link OutboxEventEntity}).
 */
public final class OutboxEventAssertions {

	private OutboxEventAssertions() {
	}

	/**
	 * Nothing was published: the events of the aggregate in the outbox are the same ones it had before,
	 * so an operation that left the aggregate unchanged stored no event.
	 */
	public static void assertNothingPublished(List<OutboxEventEntity> expected, List<OutboxEventEntity> actual) {
		assertThat(actual).extracting(OutboxEventEntity::getId)
				.containsExactlyInAnyOrderElementsOf(expected.stream().map(OutboxEventEntity::getId).toList());
	}

	/**
	 * The event goes on with the trace of the request that stored it: its {@code traceparent} has the
	 * trace id and the flags of the request, with a span of the service, a descendant of the span of the
	 * client, as its own.
	 */
	public static void assertContinuesTrace(String requestTraceParent, OutboxEventEntity actual) {
		String[] request = requestTraceParent.split("-");
		assertThat(actual.getTraceParent()).as("traceparent of the event").isNotNull();
		String[] event = actual.getTraceParent().split("-");
		assertThat(event).as("parts of the traceparent of the event").hasSize(4);
		assertThat(event[0]).as("version").isEqualTo(request[0]);
		assertThat(event[1]).as("trace id").isEqualTo(request[1]);
		assertThat(event[2]).as("span id").matches("[0-9a-f]{16}").isNotEqualTo(request[2]);
		assertThat(event[3]).as("flags").isEqualTo(request[3]);
	}

}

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

}

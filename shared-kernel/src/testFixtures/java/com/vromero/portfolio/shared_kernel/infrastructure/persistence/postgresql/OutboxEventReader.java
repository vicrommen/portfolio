package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.UUID;

/**
 * Reads the events stored in the outbox, for the tests that check what a use case published. The
 * application never reads the outbox (Debezium does), so it has no read port: this reader uses the
 * Spring Data repository of the outbox, which is package-private, from the same package.
 * <p>
 * A bean of the tests only: a test suite registers it with {@code @Import(OutboxEventReader.class)} and
 * injects it. Its constructor is package-private, so only Spring creates it.
 */
public final class OutboxEventReader {

	private final OutboxEventJpaRepository outboxEventJpaRepository;

	OutboxEventReader(OutboxEventJpaRepository outboxEventJpaRepository) {
		this.outboxEventJpaRepository = outboxEventJpaRepository;
	}

	/** The events stored in the outbox for the given aggregate. */
	public List<OutboxEventEntity> findByAggregateId(UUID aggregateId) {
		return outboxEventJpaRepository.findAll().stream()
				.filter(event -> event.getAggregateId().equals(aggregateId))
				.toList();
	}

}

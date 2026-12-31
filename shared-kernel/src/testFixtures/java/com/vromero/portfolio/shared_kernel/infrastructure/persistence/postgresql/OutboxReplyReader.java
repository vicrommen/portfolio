package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.UUID;

/**
 * Reads the replies stored in the outbox, for the tests that check the reply of a command. A bean of the tests
 * only, registered like {@link OutboxEventReader}.
 */
public final class OutboxReplyReader {

	private final OutboxReplyJpaRepository outboxReplyJpaRepository;

	OutboxReplyReader(OutboxReplyJpaRepository outboxReplyJpaRepository) {
		this.outboxReplyJpaRepository = outboxReplyJpaRepository;
	}

	/** The replies stored in the outbox for the given command. */
	public List<OutboxReplyEntity> findByCommandId(UUID commandId) {
		return outboxReplyJpaRepository.findAll().stream()
				.filter(reply -> reply.getCommandId().equals(commandId))
				.toList();
	}

}

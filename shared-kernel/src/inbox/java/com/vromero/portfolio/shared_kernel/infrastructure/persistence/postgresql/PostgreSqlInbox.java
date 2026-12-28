package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Clock;
import java.util.UUID;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;

/**
 * PostgreSQL (JPA) adapter of the {@link Inbox} port: stores each message in the {@code inbox_messages}
 * table, whose primary key tells whether it was already processed.
 */
class PostgreSqlInbox implements Inbox {

	private final InboxMessageJpaRepository inboxMessageJpaRepository;
	private final Clock clock;

	PostgreSqlInbox(InboxMessageJpaRepository inboxMessageJpaRepository, Clock clock) {
		this.inboxMessageJpaRepository = inboxMessageJpaRepository;
		this.clock = clock;
	}

	/**
	 * Stores the message in the transaction of the caller, together with the changes of its processing: it
	 * never opens a transaction of its own. A repeated message marks that transaction to be rolled back.
	 *
	 * @throws MessageAlreadyProcessedException if the message was already processed
	 * @throws org.springframework.transaction.IllegalTransactionStateException if there is no transaction
	 */
	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void register(UUID messageId, MessageType type) {
		InboxMessageEntity message = new InboxMessageEntity(new InboxMessageEntityId(messageId, type),
				clock.instant());
		if (inboxMessageJpaRepository.insertIfAbsent(message) == 0) {
			throw new MessageAlreadyProcessedException(messageId, type);
		}
	}

}

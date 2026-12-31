package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Clock;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.shared_kernel.application.command.Reply;
import com.vromero.portfolio.shared_kernel.application.command.ReplyPublisher;

/**
 * PostgreSQL (JPA) adapter of the {@link ReplyPublisher} port: translates each reply with the
 * {@link OutboxReplyMapper} and stores it in the {@code outbox_replies} table, with the trace context of its
 * command.
 */
class PostgreSqlReplyPublisher implements ReplyPublisher {

	private final OutboxReplyMapper outboxReplyMapper;
	private final OutboxReplyJpaRepository outboxReplyJpaRepository;
	private final Clock clock;
	private final TraceContextSource traceContextSource;

	PostgreSqlReplyPublisher(OutboxReplyMapper outboxReplyMapper, OutboxReplyJpaRepository outboxReplyJpaRepository,
			Clock clock, TraceContextSource traceContextSource) {
		this.outboxReplyMapper = outboxReplyMapper;
		this.outboxReplyJpaRepository = outboxReplyJpaRepository;
		this.clock = clock;
		this.traceContextSource = traceContextSource;
	}

	/**
	 * Stores the reply in the transaction of the caller, together with the changes of its command.
	 *
	 * @throws org.springframework.transaction.IllegalTransactionStateException if there is no transaction
	 */
	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void publish(Reply reply) {
		outboxReplyJpaRepository
				.save(outboxReplyMapper.toOutboxReply(reply, clock.instant(), traceContextSource.current()));
	}

}

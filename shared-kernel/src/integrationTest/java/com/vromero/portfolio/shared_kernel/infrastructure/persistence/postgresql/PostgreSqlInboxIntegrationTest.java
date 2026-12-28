package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

@Import(PostgreSqlInboxIntegrationTest.FixedClock.class)
class PostgreSqlInboxIntegrationTest extends AbstractIntegrationTest {

	@TestConfiguration
	static class FixedClock {

		@Bean
		Clock clock() {
			return InstantMother.fixedClock();
		}

	}

	@Autowired
	private Inbox inbox;

	@Autowired
	private InboxMessageJpaRepository inboxMessageJpaRepository;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void registersANewMessage() {
		// Given a message that was never processed
		UUID messageId = Uuid.generate();

		// When it is registered in a transaction
		register(messageId);

		// Then it is stored with the moment of its processing
		assertThat(inboxMessageJpaRepository.findById(idOf(messageId))).get()
				.extracting(InboxMessageEntity::getProcessedAt).isEqualTo(InstantMother.now());
	}

	@Test
	void storesTheNameOfTheType() {
		// Given a message that was never processed
		UUID messageId = Uuid.generate();

		// When it is registered in a transaction
		register(messageId);

		// Then its type is stored as the name of the constant
		assertThat(jdbcTemplate.queryForObject("select type from inbox_messages where id = ?", String.class, messageId))
				.isEqualTo("EVENT");
	}

	@Test
	void rejectsAMessageAlreadyProcessed() {
		// Given a message already processed
		UUID messageId = Uuid.generate();
		register(messageId);

		// When it is registered again
		// Then it is rejected, naming the message
		assertThatThrownBy(() -> register(messageId)).isInstanceOf(MessageAlreadyProcessedException.class)
				.hasMessage("Message " + messageId + " of type EVENT was already processed");
	}

	@Test
	void undoesTheChangesOfARepeatedMessage() {
		// Given a message already processed, and a change made by processing it again
		UUID messageId = Uuid.generate();
		UUID change = Uuid.generate();
		register(messageId);

		// When it is registered after the change, in the same transaction
		// Then it is rejected, and the change is rolled back
		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
			inbox.register(change, MessageType.EVENT);
			inbox.register(messageId, MessageType.EVENT);
		})).isInstanceOf(MessageAlreadyProcessedException.class);
		assertThat(inboxMessageJpaRepository.findById(idOf(change))).isEmpty();
	}

	@Test
	void undoesTheChangesOfARepeatedMessageEvenIfItsRejectionIsIgnored() {
		// Given a message already processed, and a change made by processing it again
		UUID messageId = Uuid.generate();
		UUID change = Uuid.generate();
		register(messageId);

		// When its rejection is caught inside the transaction, which goes on
		// Then the transaction cannot be committed, and the change is rolled back
		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
			inbox.register(change, MessageType.EVENT);
			try {
				inbox.register(messageId, MessageType.EVENT);
			}
			catch (MessageAlreadyProcessedException ignored) {
				// The mistake under test: the caller goes on as if nothing had happened.
			}
		})).isInstanceOf(UnexpectedRollbackException.class);
		assertThat(inboxMessageJpaRepository.findById(idOf(change))).isEmpty();
	}

	@Test
	void registersAgainAMessageWhoseProcessingFailed() {
		// Given a message registered in a transaction that was rolled back
		UUID messageId = Uuid.generate();
		transaction.executeWithoutResult(status -> {
			inbox.register(messageId, MessageType.EVENT);
			status.setRollbackOnly();
		});

		// When it is registered again
		register(messageId);

		// Then it is stored
		assertThat(inboxMessageJpaRepository.findById(idOf(messageId))).isPresent();
	}

	@Test
	void rejectsAMessageProcessedAtTheSameTime() {
		// Given a message being processed in a transaction that has not ended
		UUID messageId = Uuid.generate();

		// When it is registered in another transaction, and the first one is committed
		CompletableFuture<Void> second = registerWhileProcessing(messageId, false);

		// Then the second one waited for the first, and is rejected
		assertThat(second).failsWithin(Duration.ofSeconds(10)).withThrowableOfType(ExecutionException.class)
				.withCauseInstanceOf(MessageAlreadyProcessedException.class);
	}

	@Test
	void registersAMessageWhoseSimultaneousProcessingFailed() {
		// Given a message being processed in a transaction that has not ended
		UUID messageId = Uuid.generate();

		// When it is registered in another transaction, and the first one is rolled back
		CompletableFuture<Void> second = registerWhileProcessing(messageId, true);

		// Then the second one waited for the first, and stores it
		assertThat(second).succeedsWithin(Duration.ofSeconds(10));
		assertThat(inboxMessageJpaRepository.findById(idOf(messageId))).isPresent();
	}

	@Test
	void rejectsAMessageRegisteredOutsideATransaction() {
		// Given a message that was never processed
		UUID messageId = Uuid.generate();

		// When it is registered without a transaction
		// Then it is rejected, since it must be stored with the changes of its processing, and nothing is stored
		assertThatThrownBy(() -> inbox.register(messageId, MessageType.EVENT))
				.isInstanceOf(IllegalTransactionStateException.class);
		assertThat(inboxMessageJpaRepository.findById(idOf(messageId))).isEmpty();
	}

	/** Registers the message in a transaction of its own. */
	private void register(UUID messageId) {
		transaction.executeWithoutResult(status -> inbox.register(messageId, MessageType.EVENT));
	}

	/**
	 * Registers the message in a transaction that ends, committed or rolled back, only once a second
	 * transaction that registers the same message is waiting for it.
	 *
	 * @return the second registration, which ends after the first one
	 */
	private CompletableFuture<Void> registerWhileProcessing(UUID messageId, boolean rollback) {
		return transaction.execute(status -> {
			inbox.register(messageId, MessageType.EVENT);
			CompletableFuture<Void> second = CompletableFuture.runAsync(() -> register(messageId));
			await().atMost(Duration.ofSeconds(10)).until(this::aTransactionIsWaiting);
			if (rollback) {
				status.setRollbackOnly();
			}
			return second;
		});
	}

	/** Whether a transaction of the database is waiting for another one to end. */
	private boolean aTransactionIsWaiting() {
		return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
				"select exists (select 1 from pg_locks where locktype = 'transactionid' and not granted)",
				Boolean.class));
	}

	private static InboxMessageEntityId idOf(UUID messageId) {
		return new InboxMessageEntityId(messageId, MessageType.EVENT);
	}

}

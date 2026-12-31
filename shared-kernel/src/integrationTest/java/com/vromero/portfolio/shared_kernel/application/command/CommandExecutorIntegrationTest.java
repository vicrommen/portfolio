package com.vromero.portfolio.shared_kernel.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;
import com.vromero.portfolio.shared_kernel.domain.DomainException;
import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
import com.vromero.portfolio.shared_kernel.domain.NotFoundException;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;
import com.vromero.portfolio.shared_kernel.utils.mothers.command.CommandMother;

/**
 * The transactions of a command, with the inbox and the database. The payload of the commands is the id of the
 * change that they make: a row of the inbox, as an event, which is the only table that this test needs.
 */
class CommandExecutorIntegrationTest extends AbstractIntegrationTest {

	/** Keeps the replies, and fails while there is a {@link #failure}. */
	static class RecordingReplyPublisher implements ReplyPublisher {

		private final List<Reply> published = new ArrayList<>();
		private RuntimeException failure;

		@Override
		public void publish(Reply reply) {
			assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
			if (failure != null) {
				throw failure;
			}
			published.add(reply);
		}

	}

	@Autowired
	private Inbox inbox;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final RecordingReplyPublisher replies = new RecordingReplyPublisher();

	private CommandExecutor commandExecutor;

	@BeforeEach
	void createTheExecutor() {
		commandExecutor = new CommandExecutor(inbox, replies, transactionManager);
	}

	@Test
	void repliesThatACommandSucceeded() {
		// Given a command
		Command<UUID> command = CommandMother.withPayload(Uuid.generate());

		// When it is executed
		commandExecutor.execute(command, this::change);

		// Then its change is stored with its registration, and its issuer is told that it succeeded
		assertThat(isStored(command.payload(), MessageType.EVENT)).isTrue();
		assertThat(isStored(command.id(), MessageType.COMMAND)).isTrue();
		assertThat(replies.published).containsExactly(new Reply.Succeeded(command));
	}

	@ParameterizedTest
	@MethodSource("rejections")
	void repliesThatACommandWasRejected(DomainException rejection) {
		// Given a command
		Command<UUID> command = CommandMother.withPayload(Uuid.generate());

		// When its processing is rejected after a change
		commandExecutor.execute(command, changeAndThrow(rejection));

		// Then the change is undone, but the command is registered, and its issuer is told why it was rejected
		assertThat(isStored(command.payload(), MessageType.EVENT)).isFalse();
		assertThat(isStored(command.id(), MessageType.COMMAND)).isTrue();
		assertThat(replies.published)
				.containsExactly(new Reply.Rejected(command, rejection.code(), rejection.getMessage()));
	}

	static Stream<DomainException> rejections() {
		return Stream.of(
				new BusinessRuleViolationException("sample.not-allowed", "sample cannot be changed"),
				new NotFoundException("sample.not-found", "sample does not exist"));
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command that succeeded
		Command<UUID> command = CommandMother.withPayload(Uuid.generate());
		commandExecutor.execute(command, this::change);

		// When it is executed again
		// Then it is reported as repeated, without a second reply
		assertThatThrownBy(() -> commandExecutor.execute(command, this::change))
				.isInstanceOf(MessageAlreadyProcessedException.class);
		assertThat(replies.published).containsExactly(new Reply.Succeeded(command));
	}

	@Test
	void doesNotAcceptLaterACommandThatWasRejected() {
		// Given a command that was rejected
		Command<UUID> command = CommandMother.withPayload(Uuid.generate());
		commandExecutor.execute(command,
				changeAndThrow(new BusinessRuleViolationException("sample.not-allowed", "sample cannot be changed")));

		// When it is executed again, and it would succeed now
		// Then it is reported as repeated: nothing changes, and its only reply is the rejection
		assertThatThrownBy(() -> commandExecutor.execute(command, this::change))
				.isInstanceOf(MessageAlreadyProcessedException.class);
		assertThat(isStored(command.payload(), MessageType.EVENT)).isFalse();
		assertThat(replies.published)
				.containsExactly(new Reply.Rejected(command, "sample.not-allowed", "sample cannot be changed"));
	}

	@ParameterizedTest
	@MethodSource("failures")
	void leavesACommandThatFailedToBeProcessedAgain(RuntimeException failure) {
		// Given a command
		Command<UUID> command = CommandMother.withPayload(Uuid.generate());

		// When its processing fails after a change
		// Then the failure reaches the caller, with nothing stored and no reply
		assertThatThrownBy(() -> commandExecutor.execute(command, changeAndThrow(failure))).isSameAs(failure);
		assertThat(isStored(command.payload(), MessageType.EVENT)).isFalse();
		assertThat(isStored(command.id(), MessageType.COMMAND)).isFalse();
		assertThat(replies.published).isEmpty();
	}

	static Stream<RuntimeException> failures() {
		return Stream.of(
				new InvalidValueException("value.blank", "name", "must not be blank"),
				new IllegalStateException("an error of the code"));
	}

	@Test
	void undoesACommandWhoseReplyCannotBePublished() {
		// Given a command whose reply cannot be published
		Command<UUID> command = CommandMother.withPayload(Uuid.generate());
		replies.failure = new IllegalStateException("the reply cannot be published");

		// When it is executed
		// Then the failure reaches the caller, and neither its change nor its registration are stored
		assertThatThrownBy(() -> commandExecutor.execute(command, this::change)).isSameAs(replies.failure);
		assertThat(isStored(command.payload(), MessageType.EVENT)).isFalse();
		assertThat(isStored(command.id(), MessageType.COMMAND)).isFalse();
	}

	private void change(UUID change) {
		inbox.register(change, MessageType.EVENT);
	}

	private CommandProcessor<UUID> changeAndThrow(RuntimeException exception) {
		return change -> {
			change(change);
			throw exception;
		};
	}

	private boolean isStored(UUID id, MessageType type) {
		return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
				"select exists (select 1 from inbox_messages where id = ? and type = ?)", Boolean.class, id,
				type.name()));
	}

}

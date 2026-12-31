package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.application.command.Command;
import com.vromero.portfolio.shared_kernel.application.command.Reply;
import com.vromero.portfolio.shared_kernel.application.command.ReplyPublisher;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.command.CommandMother;

@Import({ PostgreSqlReplyPublisherIntegrationTest.FixedClock.class, OutboxReplyReader.class })
class PostgreSqlReplyPublisherIntegrationTest extends AbstractIntegrationTest {

	@TestConfiguration
	static class FixedClock {

		@Bean
		Clock clock() {
			return InstantMother.fixedClock();
		}

	}

	@Autowired
	private ReplyPublisher replyPublisher;

	@Autowired
	private OutboxReplyReader outboxReplyReader;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void storesTheReplyOfACommandThatSucceeded() {
		// Given a command
		Command<String> command = CommandMother.withPayload("renamed");

		// When the reply that it succeeded is published
		publish(new Reply.Succeeded(command));

		// Then it is stored for its issuer, without any other data
		assertStoredReply(command, "rename-sample.succeeded.v1", "{}");
	}

	@Test
	void storesTheReplyOfARejectedCommandWithItsReason() {
		// Given a command
		Command<String> command = CommandMother.withPayload("renamed");

		// When the reply that it was rejected is published
		publish(new Reply.Rejected(command, "sample.not-allowed", "sample \"A\" cannot be renamed"));

		// Then it is stored for its issuer, with the code and the message
		assertStoredReply(command, "rename-sample.rejected.v1",
				"{\"code\":\"sample.not-allowed\",\"message\":\"sample \\\"A\\\" cannot be renamed\"}");
	}

	@Test
	void storesTheTraceContextOfTheCommand() {
		// Given a command processed inside a span of a trace with vendor data
		Command<String> command = CommandMother.withPayload("renamed");
		SpanContext span = SpanContext.create("4bf92f3577b34da6a3ce929d0e0e4736", "00f067aa0ba902b7",
				TraceFlags.getSampled(), TraceState.builder().put("vendor", "value").build());

		// When its reply is published inside that span
		try (Scope scope = Context.root().with(Span.wrap(span)).makeCurrent()) {
			publish(new Reply.Succeeded(command));
		}

		// Then the row carries the trace context of the span
		OutboxReplyEntity stored = outboxReplyReader.findByCommandId(command.id()).getFirst();
		assertThat(stored.getTraceParent()).isEqualTo("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
		assertThat(stored.getTraceState()).isEqualTo("vendor=value");
	}

	@Test
	void rejectsAReplyPublishedOutsideATransaction() {
		// Given a command
		Command<String> command = CommandMother.withPayload("renamed");

		// When its reply is published without a transaction
		// Then it is rejected, since it must be stored with the changes of the command, and nothing is stored
		assertThatThrownBy(() -> replyPublisher.publish(new Reply.Succeeded(command)))
				.isInstanceOf(IllegalTransactionStateException.class);
		assertThat(outboxReplyReader.findByCommandId(command.id())).isEmpty();
	}

	@Test
	void sendsTheRepliesThroughThePublicationOfTheOutbox() {
		// When the tables of the publication that Debezium reads are listed
		List<String> tables = jdbcTemplate.queryForList(
				"select tablename from pg_publication_tables where pubname = 'outbox_publication'", String.class);

		// Then both the events and the replies are among them
		assertThat(tables).containsExactlyInAnyOrder("outbox_events", "outbox_replies");
	}

	private void publish(Reply reply) {
		transaction.executeWithoutResult(status -> replyPublisher.publish(reply));
	}

	private void assertStoredReply(Command<?> command, String type, String payload) {
		assertThat(outboxReplyReader.findByCommandId(command.id())).singleElement().satisfies(stored -> {
			assertThat(stored.getId().version()).isEqualTo(4);
			assertThat(stored.getReplyTo()).isEqualTo(command.replyTo());
			assertThat(stored.getMessageKey()).isEqualTo(command.key());
			assertThat(stored.getType()).isEqualTo(type);
			assertThat(stored.getPayload()).isEqualToIgnoringWhitespace(payload);
			assertThat(stored.getOccurredAt()).isEqualTo(InstantMother.now());
			assertThat(stored.getTraceParent()).isNull();
			assertThat(stored.getTraceState()).isNull();
		});
	}

}

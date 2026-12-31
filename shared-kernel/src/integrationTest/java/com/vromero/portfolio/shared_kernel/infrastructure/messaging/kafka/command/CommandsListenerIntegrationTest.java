package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaAdminOperations;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxReplyEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxReplyReader;

/**
 * The listener with the beans that a microservice gets, called with the messages directly: that it listens to its
 * topic is tested by the end-to-end tests of the microservices, and so is that a real broker tells which topics
 * exist.
 */
@Import({ CommandsListenerIntegrationTest.Bindings.class, OutboxReplyReader.class })
class CommandsListenerIntegrationTest extends AbstractIntegrationTest {

	record RenamePayload(String name) implements CommandPayload<RenameCommand> {

		@Override
		public RenameCommand toCommand() {
			return new RenameCommand(name);
		}

	}

	record RenameCommand(String newName) {
	}

	/** A command that is rejected when the name is "taken", and fails if it was not converted. */
	static class RenameBinding implements CommandBinding<RenamePayload, RenameCommand> {

		@Override
		public String commandType() {
			return "rename-sample.v1";
		}

		@Override
		public Class<RenamePayload> payloadType() {
			return RenamePayload.class;
		}

		@Override
		public CommandProcessor<RenameCommand> processor() {
			return command -> {
				if (command.newName().equals("taken")) {
					throw new BusinessRuleViolationException("sample.name-taken", "name is taken");
				}
			};
		}

	}

	/** A cluster whose only topic is {@code sample-service.replies}, which answers as the real one. */
	static class SampleCluster extends KafkaAdmin {

		SampleCluster() {
			super(Map.of());
		}

		@Override
		public Map<String, TopicDescription> describeTopics(String... topics) {
			if (!List.of(topics).equals(List.of("sample-service.replies"))) {
				throw new KafkaException("Failed to obtain topic descriptions", new UnknownTopicOrPartitionException());
			}
			return Map.of();
		}

		/** There is no cluster to create topics in. */
		@Override
		public void afterSingletonsInstantiated() {
		}

	}

	@TestConfiguration
	static class Bindings {

		@Bean
		RenameBinding renameBinding() {
			return new RenameBinding();
		}

		@Bean
		KafkaAdminOperations kafkaAdmin() {
			return new SampleCluster();
		}

	}

	@Autowired
	private CommandsListener commandsListener;

	@Autowired
	private OutboxReplyReader outboxReplyReader;

	@Test
	void repliesToTheIssuerOfTheCommand() {
		// Given a command
		UUID commandId = Uuid.generate();

		// When its message is received
		commandsListener.listen(message(commandId, "{\"name\": \"Sample\"}"));

		// Then its reply is stored for its issuer, with the same key
		assertThat(outboxReplyReader.findByCommandId(commandId)).singleElement().satisfies(reply -> {
			assertThat(reply.getType()).isEqualTo("rename-sample.succeeded.v1");
			assertThat(reply.getReplyTo()).isEqualTo("sample-service.replies");
			assertThat(reply.getMessageKey()).isEqualTo("process-1");
		});
	}

	@Test
	void consumesARejectedCommand() {
		// Given a command that breaks a business rule
		UUID commandId = Uuid.generate();

		// When its message is received
		commandsListener.listen(message(commandId, "{\"name\": \"taken\"}"));

		// Then it is not a failure, and its issuer is told that it was rejected
		assertThat(outboxReplyReader.findByCommandId(commandId)).extracting(OutboxReplyEntity::getType)
				.containsExactly("rename-sample.rejected.v1");
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command already processed
		UUID commandId = Uuid.generate();
		commandsListener.listen(message(commandId, "{\"name\": \"Sample\"}"));

		// When its message is received again
		commandsListener.listen(message(commandId, "{\"name\": \"Sample\"}"));

		// Then it is not a failure, and there is no second reply
		assertThat(outboxReplyReader.findByCommandId(commandId)).hasSize(1);
	}

	@ParameterizedTest
	@MethodSource("unprocessableMessages")
	void rejectsAMessageThatCannotBeProcessed(ConsumerRecord<String, String> message, String expectedReason) {
		// When a message that is not a command of this service is received
		// Then it fails, so that it reaches the error handler of the service
		assertThatThrownBy(() -> commandsListener.listen(message)).isInstanceOf(UnprocessableCommandException.class)
				.hasMessage(expectedReason);
	}

	static Stream<Arguments> unprocessableMessages() {
		UUID id = Uuid.generate();
		String payload = "{\"name\": \"Sample\"}";
		return Stream.of(
				arguments(named("no id", without("id")), "The message has no header id"),
				arguments(named("no type", without("commandType")), "The message has no header commandType"),
				arguments(named("no topic for the reply", without("replyTo")), "The message has no header replyTo"),
				arguments(named("a topic for the reply that does not exist", withReplyTo("unknown-service.replies")),
						"The topic for the reply, unknown-service.replies, does not exist"),
				arguments(named("no key", message(null, id.toString(), "rename-sample.v1", payload)),
						"The command " + id + " has no key"),
				arguments(named("an id that is not a UUID", message("process-1", "command-1", "rename-sample.v1", payload)),
						"The command command-1 cannot be read"),
				arguments(named("an unreadable payload", message(id, "not json")),
						"The command " + id + " cannot be read"),
				arguments(named("no payload", message(id, null)), "The command " + id + " cannot be read"),
				arguments(named("an unknown type", message("process-1", id.toString(), "delete-sample.v1", payload)),
						"The command delete-sample.v1 is not processed by this service"));
	}

	@Test
	void rejectsTwoBindingsOfTheSameCommand() {
		// Given two bindings of the same command
		List<CommandBinding<?, ?>> bindings = List.of(new RenameBinding(), new RenameBinding());

		// When they are collected
		// Then they are rejected, naming the command
		assertThatThrownBy(() -> new CommandBindings(bindings)).isInstanceOf(IllegalStateException.class)
				.hasMessageStartingWith("Two command bindings receive rename-sample.v1");
	}

	private static ConsumerRecord<String, String> without(String header) {
		ConsumerRecord<String, String> message = message(Uuid.generate(), "{\"name\": \"Sample\"}");
		message.headers().remove(header);
		return message;
	}

	private static ConsumerRecord<String, String> withReplyTo(String replyTo) {
		ConsumerRecord<String, String> message = without("replyTo");
		message.headers().add("replyTo", replyTo.getBytes(StandardCharsets.UTF_8));
		return message;
	}

	private static ConsumerRecord<String, String> message(UUID id, String payload) {
		return message("process-1", id.toString(), "rename-sample.v1", payload);
	}

	private static ConsumerRecord<String, String> message(String key, String id, String type, String payload) {
		ConsumerRecord<String, String> message = new ConsumerRecord<>("sample-service.commands", 0, 0, key, payload);
		message.headers().add("id", id.getBytes(StandardCharsets.UTF_8));
		message.headers().add("commandType", type.getBytes(StandardCharsets.UTF_8));
		message.headers().add("replyTo", "sample-service.replies".getBytes(StandardCharsets.UTF_8));
		return message;
	}

}

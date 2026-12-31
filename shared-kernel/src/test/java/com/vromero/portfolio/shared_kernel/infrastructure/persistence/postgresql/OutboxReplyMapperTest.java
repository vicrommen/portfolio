package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import com.vromero.portfolio.shared_kernel.application.command.Command;
import com.vromero.portfolio.shared_kernel.application.command.Reply;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.command.CommandMother;

class OutboxReplyMapperTest {

	private static final TraceContext TRACE = new TraceContext("00-trace-span-01", "vendor=value");

	private final OutboxReplyMapper mapper = new OutboxReplyMapper(JsonMapper.builder().build());

	@Test
	void translatesTheReplyOfACommandThatSucceeded() {
		// Given a command that succeeded, rename-sample.v1
		Command<String> command = CommandMother.withPayload("renamed");

		// When its reply is translated
		OutboxReplyEntity row = mapper.toOutboxReply(new Reply.Succeeded(command), InstantMother.now(), TRACE);

		// Then it is addressed to its issuer, and its type has the result before the version
		assertAddressedToTheIssuerOf(command, row);
		assertThat(row.getType()).isEqualTo("rename-sample.succeeded.v1");
		assertThat(row.getPayload()).isEqualTo("{}");
	}

	@Test
	void translatesTheReplyOfARejectedCommand() {
		// Given a command that was rejected, rename-sample.v1
		Command<String> command = CommandMother.withPayload("renamed");

		// When its reply is translated
		OutboxReplyEntity row = mapper.toOutboxReply(
				new Reply.Rejected(command, "sample.not-allowed", "sample cannot be renamed"), InstantMother.now(),
				TRACE);

		// Then it is addressed to its issuer, with the reason as its payload
		assertAddressedToTheIssuerOf(command, row);
		assertThat(row.getType()).isEqualTo("rename-sample.rejected.v1");
		assertThat(row.getPayload())
				.isEqualTo("{\"code\":\"sample.not-allowed\",\"message\":\"sample cannot be renamed\"}");
	}

	private static void assertAddressedToTheIssuerOf(Command<?> command, OutboxReplyEntity row) {
		assertThat(row.getId().version()).isEqualTo(4);
		assertThat(row.getCommandId()).isEqualTo(command.id());
		assertThat(row.getReplyTo()).isEqualTo(command.replyTo());
		assertThat(row.getMessageKey()).isEqualTo(command.key());
		assertThat(row.getOccurredAt()).isEqualTo(InstantMother.now());
		assertThat(row.getTraceParent()).isEqualTo("00-trace-span-01");
		assertThat(row.getTraceState()).isEqualTo("vendor=value");
	}

}

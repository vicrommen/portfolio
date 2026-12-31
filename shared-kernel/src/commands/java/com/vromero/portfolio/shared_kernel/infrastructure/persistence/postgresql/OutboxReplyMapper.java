package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.Map;

import tools.jackson.databind.json.JsonMapper;

import com.vromero.portfolio.shared_kernel.application.command.Command;
import com.vromero.portfolio.shared_kernel.application.command.Reply;

/**
 * Translates each {@link Reply} into its row of the outbox, the message that its issuer receives.
 * <p>
 * The type of a reply is the one of its command with the result before the version: a {@code reserve-stock.v1} is
 * replied to with {@code reserve-stock.succeeded.v1} or {@code reserve-stock.rejected.v1}.
 */
class OutboxReplyMapper {

	private static final String SUCCEEDED = "succeeded";
	private static final String REJECTED = "rejected";

	/** Payload of a rejection: its members are the contract with the issuers of the commands. */
	private record RejectedPayload(String code, String message) {
	}

	private final JsonMapper jsonMapper;

	OutboxReplyMapper(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	OutboxReplyEntity toOutboxReply(Reply reply, Instant occurredAt, TraceContext traceContext) {
		Command<?> command = reply.command();
		return switch (reply) {
			case Reply.Succeeded succeeded -> new OutboxReplyEntity(command, replyType(command, SUCCEEDED),
					toJson(Map.of()), occurredAt, traceContext);
			case Reply.Rejected rejected -> new OutboxReplyEntity(command, replyType(command, REJECTED),
					toJson(new RejectedPayload(rejected.code(), rejected.message())), occurredAt, traceContext);
		};
	}

	/** The type of the command, {@code <name>.<version>}, with the result between both parts. */
	private static String replyType(Command<?> command, String result) {
		int versionSeparator = command.type().lastIndexOf('.');
		String name = command.type().substring(0, versionSeparator);
		String version = command.type().substring(versionSeparator + 1);
		return String.join(".", name, result, version);
	}

	private String toJson(Object payload) {
		return jsonMapper.writeValueAsString(payload);
	}

}

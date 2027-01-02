package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerRecord;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxReplyEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * What the assertions of the replies to each command share: everything but the type and the payload, which each
 * one writes as literals (ADR-0084).
 */
final class CommandReplyAssertions {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private CommandReplyAssertions() {
	}

	/** A single reply, sent to the topic where the issuer reads them and with the key of its command. */
	static void assertReplied(ProducerRecord<String, String> command, String expectedType,
			Map<String, String> expectedPayload, List<OutboxReplyEntity> actual) {
		assertThat(actual).hasSize(1);
		OutboxReplyEntity reply = actual.getFirst();
		assertThat(reply.getType()).isEqualTo(expectedType);
		assertThat(reply.getReplyTo()).isEqualTo("order-service.replies");
		assertThat(reply.getMessageKey()).isEqualTo(command.key());
		assertThat(JSON.readTree(reply.getPayload())).isEqualTo(JSON.valueToTree(expectedPayload));
	}

}

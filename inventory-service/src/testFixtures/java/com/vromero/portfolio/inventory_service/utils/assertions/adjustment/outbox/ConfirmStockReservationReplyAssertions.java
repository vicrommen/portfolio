package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerRecord;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxReplyEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Reusable checks for the rows of the outbox with the replies to the {@code confirm-stock-reservation.v1} commands.
 * Types, members and values are written as literals, never with the constants of the service (ADR-0084).
 */
public final class ConfirmStockReservationReplyAssertions {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ConfirmStockReservationReplyAssertions() {
	}

	/** The command got a single reply, which tells its issuer that the reservation was confirmed. */
	public static void assertRepliedAsSucceeded(ProducerRecord<String, String> command, List<OutboxReplyEntity> actual) {
		assertReplied(command, "confirm-stock-reservation.succeeded.v1", Map.of(), actual);
	}

	/** The command got a single reply, which tells its issuer why the reservation was not confirmed. */
	public static void assertRepliedAsRejected(ProducerRecord<String, String> command, String expectedCode,
			String expectedMessage, List<OutboxReplyEntity> actual) {
		assertReplied(command, "confirm-stock-reservation.rejected.v1",
				Map.of("code", expectedCode, "message", expectedMessage), actual);
	}

	/** A single reply, sent to the topic where the issuer reads them and with the key of its command. */
	private static void assertReplied(ProducerRecord<String, String> command, String expectedType,
			Map<String, String> expectedPayload, List<OutboxReplyEntity> actual) {
		assertThat(actual).hasSize(1);
		OutboxReplyEntity reply = actual.getFirst();
		assertThat(reply.getType()).isEqualTo(expectedType);
		assertThat(reply.getReplyTo()).isEqualTo("order-service.replies");
		assertThat(reply.getMessageKey()).isEqualTo(command.key());
		assertThat(JSON.readTree(reply.getPayload())).isEqualTo(JSON.valueToTree(expectedPayload));
	}

}

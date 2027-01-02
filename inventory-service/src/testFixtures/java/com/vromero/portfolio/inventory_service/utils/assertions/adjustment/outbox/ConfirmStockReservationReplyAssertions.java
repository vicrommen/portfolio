package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.CommandReplyAssertions.assertReplied;

import java.util.List;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerRecord;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxReplyEntity;

/**
 * Reusable checks for the rows of the outbox with the replies to the {@code confirm-stock-reservation.v1} commands.
 * Types, members and values are written as literals, never with the constants of the service (ADR-0084).
 */
public final class ConfirmStockReservationReplyAssertions {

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

}

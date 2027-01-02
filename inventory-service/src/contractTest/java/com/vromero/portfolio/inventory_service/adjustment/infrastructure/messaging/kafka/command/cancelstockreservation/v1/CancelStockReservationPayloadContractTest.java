package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.cancelstockreservation.v1;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.dsl.LambdaDsl;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;

import tools.jackson.databind.json.JsonMapper;

/**
 * Writes the contract of the {@code cancel-stock-reservation.v1} command with orchestration-service, its issuer and so the
 * provider of the message: the headers and the members that this service reads.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "orchestration-service", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class CancelStockReservationPayloadContractTest {

	private static final UUID ADJUSTMENT_ID = UUID.fromString("3f0b8c56-9d1e-4a27-b6c4-52e7d80f1a93");
	private static final String UUID_FORMAT = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}";
	private static final String REPLIES_TOPIC_FORMAT = "[a-z-]+\\.replies";

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Pact(consumer = "inventory-service")
	V4Pact cancelStockReservation(MessagePactBuilder builder) {
		return builder
				.expectsToReceive("a cancel-stock-reservation.v1 command")
				.withMetadata(headers -> headers
						.add("commandType", "cancel-stock-reservation.v1")
						.matchRegex("id", UUID_FORMAT, "a1c47f36-2e5b-4d90-8b1c-6f3e9d7a0b52")
						.matchRegex("replyTo", REPLIES_TOPIC_FORMAT, "orchestration-service.replies"))
				.withContent(LambdaDsl.newJsonBody(payload -> payload
						.uuid("adjustmentId", ADJUSTMENT_ID))
						.build())
				.toPact(V4Pact.class);
	}

	@Test
	@PactTestFor(pactMethod = "cancelStockReservation")
	void readsTheAdjustment(List<V4Interaction.AsynchronousMessage> messages) {
		// Given the message of the contract
		String message = messages.getFirst().getContents().getContents().valueAsString();

		// When its payload is read
		CancelStockReservationPayload payload = jsonMapper.readValue(message, CancelStockReservationPayload.class);

		// Then it has every member that this service needs
		assertThat(payload).isEqualTo(new CancelStockReservationPayload(ADJUSTMENT_ID));
	}

}

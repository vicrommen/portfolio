package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.rejectorder.v1;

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
 * Writes the contract of the {@code reject-order.v1} command with orchestration-service, its issuer and so the
 * provider of the message: the headers and the members that this service reads.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "orchestration-service", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class RejectOrderPayloadContractTest {

	private static final UUID ORDER_ID = UUID.fromString("3f0b8c56-9d1e-4a27-b6c4-52e7d80f1a93");
	private static final String REASON = "A product is out of stock";
	private static final String UUID_FORMAT = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}";
	private static final String REPLIES_TOPIC_FORMAT = "[a-z-]+\\.replies";

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Pact(consumer = "order-service")
	V4Pact rejectOrder(MessagePactBuilder builder) {
		return builder
				.expectsToReceive("a reject-order.v1 command")
				.withMetadata(headers -> headers
						.add("commandType", "reject-order.v1")
						.matchRegex("id", UUID_FORMAT, "5e9d2b70-4c8a-4f13-a6d7-90b1e3f2c845")
						.matchRegex("replyTo", REPLIES_TOPIC_FORMAT, "orchestration-service.replies"))
				.withContent(LambdaDsl.newJsonBody(payload -> payload
						.uuid("orderId", ORDER_ID)
						.stringType("rejectionReason", REASON))
						.build())
				.toPact(V4Pact.class);
	}

	@Test
	@PactTestFor(pactMethod = "rejectOrder")
	void readsTheOrderAndTheReason(List<V4Interaction.AsynchronousMessage> messages) {
		// Given the message of the contract
		String message = messages.getFirst().getContents().getContents().valueAsString();

		// When its payload is read
		RejectOrderPayload payload = jsonMapper.readValue(message, RejectOrderPayload.class);

		// Then it has every member that this service needs
		assertThat(payload).isEqualTo(new RejectOrderPayload(ORDER_ID, REASON));
	}

}

package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.reservestock.v1;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.reservestock.v1.ReserveStockPayload.ProductUnits;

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
 * Writes the contract of the {@code reserve-stock.v1} command with orchestration-service, its issuer and so the provider of
 * the message: the headers and the members that this service reads.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "orchestration-service", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class ReserveStockPayloadContractTest {

	private static final UUID ADJUSTMENT_ID = UUID.fromString("3f0b8c56-9d1e-4a27-b6c4-52e7d80f1a93");
	private static final UUID PRODUCT_ID = UUID.fromString("70892977-35f2-4769-8a45-0c7dc98ff618");
	private static final String UUID_FORMAT = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}";
	private static final String REPLIES_TOPIC_FORMAT = "[a-z-]+\\.replies";

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Pact(consumer = "inventory-service")
	V4Pact reserveStock(MessagePactBuilder builder) {
		return builder
				.expectsToReceive("a reserve-stock.v1 command")
				.withMetadata(headers -> headers
						.add("commandType", "reserve-stock.v1")
						.matchRegex("id", UUID_FORMAT, "c2a7e4d1-6b3f-4c58-9e0a-1d8f5b7c3a62")
						.matchRegex("replyTo", REPLIES_TOPIC_FORMAT, "orchestration-service.replies"))
				.withContent(LambdaDsl.newJsonBody(payload -> payload
						.uuid("adjustmentId", ADJUSTMENT_ID)
						.minArrayLike("products", 1, product -> product
								.uuid("productId", PRODUCT_ID)
								.integerType("units", 2)))
						.build())
				.toPact(V4Pact.class);
	}

	@Test
	@PactTestFor(pactMethod = "reserveStock")
	void readsTheAdjustmentAndTheUnitsOfEachProduct(List<V4Interaction.AsynchronousMessage> messages) {
		// Given the message of the contract
		String message = messages.getFirst().getContents().getContents().valueAsString();

		// When its payload is read
		ReserveStockPayload payload = jsonMapper.readValue(message, ReserveStockPayload.class);

		// Then it has every member that this service needs
		assertThat(payload)
				.isEqualTo(new ReserveStockPayload(ADJUSTMENT_ID, List.of(new ProductUnits(PRODUCT_ID, 2))));
	}

}

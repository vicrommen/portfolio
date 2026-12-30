package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.productupdated.v1;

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
 * Writes the contract of the {@code product.updated.v1} event with catalog-service, its provider: only the
 * headers and the members that this service reads, so catalog-service can change the others freely.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "catalog-service", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class ProductUpdatedPayloadContractTest {

	private static final UUID PRODUCT_ID = UUID.fromString("70892977-35f2-4769-8a45-0c7dc98ff618");
	private static final String UUID_FORMAT = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}";

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Pact(consumer = "inventory-service")
	V4Pact productUpdated(MessagePactBuilder builder) {
		return builder
				.expectsToReceive("a product.updated.v1 event")
				.withMetadata(headers -> headers
						.add("eventType", "product.updated.v1")
						.matchRegex("id", UUID_FORMAT, "5d3c1c0e-2f6b-4b1a-8f0d-6a7e9c2b4d18"))
				.withContent(LambdaDsl.newJsonBody(payload -> payload
						.uuid("productId", PRODUCT_ID)
						.stringType("name", "Trail running shoes"))
						.build())
				.toPact(V4Pact.class);
	}

	@Test
	@PactTestFor(pactMethod = "productUpdated")
	void readsTheProductAndItsNewName(List<V4Interaction.AsynchronousMessage> messages) {
		// Given the message of the contract
		String message = messages.getFirst().getContents().getContents().valueAsString();

		// When its payload is read
		ProductUpdatedPayload payload = jsonMapper.readValue(message, ProductUpdatedPayload.class);

		// Then it has every member that this service needs
		assertThat(payload).isEqualTo(new ProductUpdatedPayload(PRODUCT_ID, "Trail running shoes"));
	}

}

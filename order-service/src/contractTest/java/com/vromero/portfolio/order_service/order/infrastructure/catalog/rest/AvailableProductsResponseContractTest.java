package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Currency;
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
 * Writes the contract of the page of available products with catalog-service, its provider: only the
 * members that this service reads, so catalog-service can change the others freely.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "catalog-service", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class AvailableProductsResponseContractTest {

	private static final UUID PRODUCT_ID = UUID.fromString("70892977-35f2-4769-8a45-0c7dc98ff618");

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@Pact(consumer = "order-service")
	V4Pact availableProducts(MessagePactBuilder builder) {
		return builder
				.expectsToReceive("a page of available products")
				.withContent(LambdaDsl.newJsonBody(page -> page
						.minArrayLike("items", 1, product -> product
								.uuid("id", PRODUCT_ID)
								.stringType("name", "Running shoes")
								.object("price", price -> price
										.stringType("amount", "89.90")
										.stringType("currency", "EUR"))))
						.build())
				.toPact(V4Pact.class);
	}

	@Test
	@PactTestFor(pactMethod = "availableProducts")
	void readsTheNameAndThePriceOfTheProducts(List<V4Interaction.AsynchronousMessage> messages) {
		// Given the answer of the contract
		String answer = messages.getFirst().getContents().getContents().valueAsString();

		// When it is read
		AvailableProductsResponse response = jsonMapper.readValue(answer, AvailableProductsResponse.class);

		// Then it has every member that this service needs
		assertThat(response).isEqualTo(new AvailableProductsResponse(List.of(
				new AvailableProductsResponse.Item(PRODUCT_ID, "Running shoes", new AvailableProductsResponse.Money(
						new BigDecimal("89.90"), Currency.getInstance("EUR"))))));
	}

}

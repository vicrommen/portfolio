package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductCreated;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;

import tools.jackson.databind.json.JsonMapper;

/**
 * Verifies that the events of the product are published as their consumers expect, with the contracts that
 * they wrote. Each message of a contract is built by the method annotated with its description, from an
 * event of the domain and its real mapper.
 */
@Provider("catalog-service")
@PactFolder("../contracts")
class ProductEventsContractTest {

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	@BeforeEach
	void verifyMessages(PactVerificationContext context) {
		context.setTarget(new MessageTestTarget());
	}

	@TestTemplate
	@ExtendWith(PactVerificationInvocationContextProvider.class)
	void publishesTheMessageThatItsConsumerExpects(PactVerificationContext context) {
		context.verifyInteraction();
	}

	@PactVerifyProvider("a product.created.v1 event")
	MessageAndMetadata productCreated() {
		Result<Product, ProductEvent> created = Product.create(ProductNameMother.random(), DescriptionMother.random(),
				PriceMother.random(), InstantMother.fixedClock());
		return message(new ProductCreatedOutboxEventMapper(jsonMapper)
				.toOutboxEvent((ProductCreated) created.event().orElseThrow()));
	}

	/** The message that Debezium publishes for a row of the outbox: its payload, with its headers (ADR-0092). */
	private static MessageAndMetadata message(OutboxEventEntity event) {
		return new MessageAndMetadata(event.getPayload().getBytes(StandardCharsets.UTF_8), Map.of(
				"id", event.getId().toString(),
				"eventType", event.getType(),
				"occurredAt", event.getOccurredAt().toString()));
	}

}

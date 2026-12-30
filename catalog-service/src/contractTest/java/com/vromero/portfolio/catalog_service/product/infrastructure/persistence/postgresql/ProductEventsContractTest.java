package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductCreated;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductUpdated;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.AvailableProductResponseAssembler;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiJsonMapperBuilderCustomizer;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;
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
 * Verifies that the events of the product, and the answers of its API, are what their consumers expect, with
 * the contracts that they wrote. Each message of a contract is built by the method annotated with its description, from an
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

	@PactVerifyProvider("a product.updated.v1 event")
	MessageAndMetadata productUpdated() {
		Product product = ProductMother.random();
		Result<Product, ProductEvent> updated = product.update(product.version(),
				Optional.of(ProductNameMother.other()), Optional.empty(), Optional.empty(), Optional.empty(),
				InstantMother.fixedClock());
		return message(new ProductUpdatedOutboxEventMapper(jsonMapper)
				.toOutboxEvent((ProductUpdated) updated.event().orElseThrow()));
	}

	/** The answer of {@code GET /api/v1/available-products}, with the JSON types of the API (ADR-0053). */
	@PactVerifyProvider("a page of available products")
	String availableProducts() {
		JsonMapper.Builder apiMapper = JsonMapper.builder();
		new ApiJsonMapperBuilderCustomizer().customize(apiMapper);
		return apiMapper.build().writeValueAsString(PageResponse.of(
				Page.of(List.of(ProductMother.random()), 0, 20, 1), AvailableProductResponseAssembler::toResponse));
	}

	/** The message that Debezium publishes for a row of the outbox: its payload, with its headers (ADR-0092). */
	private static MessageAndMetadata message(OutboxEventEntity event) {
		return new MessageAndMetadata(event.getPayload().getBytes(StandardCharsets.UTF_8), Map.of(
				"id", event.getId().toString(),
				"eventType", event.getType(),
				"occurredAt", event.getOccurredAt().toString()));
	}

}

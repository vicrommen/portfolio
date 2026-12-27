package com.vromero.portfolio.catalog_service.product;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertStoredAsCreated;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertNotSameProduct;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertRepresents;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertPublishedAsCreated;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother.withAmount;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother.withCurrency;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother.withDescription;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother.withName;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother.withoutPrice;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.LocationAssertions.assertPointsTo;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.catalog_service.AbstractEndToEndTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.create.CreateProductRequest;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Use case: a product is added to the catalog, {@code POST /api/v1/products} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the product that is stored and answered, the event it publishes
 * through the outbox, and every part of the request that the domain rejects, with its complete error
 * response. The valid request has a price in euros; each rejected request changes one value of it.
 */
class CreateProductEndToEndTest extends AbstractEndToEndTest {

	private static final String PRODUCTS = "/api/v1/products";

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@Test
	void storesTheProductAndAnswersItWithItsLocationAndETag() {
		// Given the data of a product
		ProductName name = ProductNameMother.random();
		Description description = DescriptionMother.random();
		Price price = PriceMother.random();

		// When it is created
		EntityExchangeResult<ProductResponse> result = create(
				CreateProductRequestMother.from(name, description, price))
				.expectStatus().isCreated()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(ProductResponse.class)
				.returnResult();

		// Then it is stored as a new available product, with the data of the request
		ProductResponse response = result.getResponseBody();
		Product stored = productQueryRepository.findById(ProductId.of(response.id())).orElseThrow();
		assertStoredAsCreated(name, description, price, stored);

		// And the response is the stored product, and points to it
		assertRepresents(stored, response);
		assertPointsTo(PRODUCTS + "/" + stored.id(), result.getResponseHeaders().getLocation());

		// And the event of the product having been created is stored in the outbox, to be published
		assertPublishedAsCreated(stored, outboxEventReader.findByAggregateId(stored.id().value()));
	}

	@Test
	void createsANewProductOnEveryRequest() {
		// Given a request that has already created a product
		CreateProductRequest request = CreateProductRequestMother.random();
		ProductResponse first = created(request);

		// When it is sent again
		ProductResponse second = created(request);

		// Then another product is created: creating is not idempotent
		assertNotSameProduct(first, second);
	}

	@ParameterizedTest
	@MethodSource("invalidRequests")
	void rejectsAnInvalidValueNamingIt(CreateProductRequest request, String expectedCode, String expectedField,
			String expectedDetail) {
		// Given a request with a missing or invalid value
		// When the product is created
		ResponseSpec response = create(request);

		// Then the domain rejects it, naming the value
		assertAnswers(ProblemDetailMother.invalidValue(expectedCode, expectedField, expectedDetail, PRODUCTS),
				response);
	}

	static Stream<Arguments> invalidRequests() {
		CreateProductRequest valid = CreateProductRequestMother.random();
		return Stream.of(
				// Name
				invalid("no name", withName(valid, null),
						"value.required", "name", "name must not be null"),
				invalid("a blank name", withName(valid, "   "),
						"value.blank", "name", "name must not be blank"),
				invalid("a name of several lines", withName(valid, "a\nb"),
						"value.multi-line", "name", "name must be a single line"),
				invalid("a too long name", withName(valid, "a".repeat(101)),
						"value.too-long", "name", "name must have at most 100 characters, but had 101"),
				// Description
				invalid("no description", withDescription(valid, null),
						"value.required", "description", "description must not be null"),
				invalid("a blank description", withDescription(valid, "   "),
						"value.blank", "description", "description must not be blank"),
				invalid("a too long description", withDescription(valid, "a".repeat(2001)),
						"value.too-long", "description", "description must have at most 2000 characters, but had 2001"),
				// Price
				invalid("no price", withoutPrice(valid),
						"value.required", "price.amount", "price.amount must not be null"),
				invalid("no price amount", withAmount(valid, null),
						"value.required", "price.amount", "price.amount must not be null"),
				invalid("no price currency", withCurrency(valid, null),
						"value.required", "price.currency", "price.currency must not be null"),
				invalid("a price of zero", withAmount(valid, BigDecimal.ZERO),
						"value.zero", "price", "price must not be zero"),
				invalid("a negative price", withAmount(valid, new BigDecimal("-1")),
						"value.negative", "price", "price must not be negative: -1.00"),
				invalid("a price with too many decimals", withAmount(valid, new BigDecimal("12.505")),
						"value.too-many-decimals", "price", "price must have at most 2 decimals in EUR: 12.505"));
	}

	private ResponseSpec create(CreateProductRequest request) {
		return client.post()
				.uri(PRODUCTS)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange();
	}

	private ProductResponse created(CreateProductRequest request) {
		return create(request).expectStatus().isCreated().expectBody(ProductResponse.class)
				.returnResult().getResponseBody();
	}

	private static Arguments invalid(String scenario, CreateProductRequest request, String code, String field,
			String detail) {
		return arguments(named(scenario, request), code, field, detail);
	}

}

package com.vromero.portfolio.catalog_service.product;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameState;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertStoredAsUpdated;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertRepresents;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertPublishedAsUpdated;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update.UpdateProductRequestMother.onlyAmount;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update.UpdateProductRequestMother.onlyCurrency;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update.UpdateProductRequestMother.onlyDescription;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update.UpdateProductRequestMother.onlyName;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient.RequestBodySpec;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.catalog_service.AbstractEndToEndTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.update.UpdateProductRequest;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.ProductProblemDetailMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update.UpdateProductRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Use case: the data of a product is changed, {@code PATCH /api/v1/products/{id}} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: each part of the data changed on its own and all at once, with
 * the rest kept as it was, the event it publishes, the requests that change nothing, every value that
 * the domain rejects, and the errors of {@code If-Match} and of the product, which change and publish
 * nothing. The products are stored directly, with a price of 12.50 EUR.
 */
class UpdateProductEndToEndTest extends AbstractEndToEndTest {

	private static final String PRODUCTS = "/api/v1/products/";

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@ParameterizedTest
	@MethodSource("changes")
	void storesTheNewDataKeepingTheRestAndAnswersTheProductWithItsNewETag(UpdateProductRequest request,
			ProductName name, Description description, Price price) {
		// Given a product, read by the client with its ETag
		Product product = storedProduct(ProductMother.random());
		UUID id = product.id().value();
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When it is updated
		ProductResponse response = answered(update(id, "\"0\"", request), "\"1\"");

		// Then it is stored with the data that was sent, and the rest as it was
		Product stored = stored(id);
		assertStoredAsUpdated(product, name, description, price, stored);

		// And the response is the stored product
		assertRepresents(stored, response);

		// And the event of the product having been updated, with only what changed, is stored in the outbox
		assertPublishedAsUpdated(product, stored, events, outboxEventReader.findByAggregateId(id));
	}

	static Stream<Arguments> changes() {
		ProductName name = ProductNameMother.random();
		Description description = DescriptionMother.random();
		Price price = PriceMother.random();
		ProductName otherName = ProductNameMother.other();
		Description otherDescription = DescriptionMother.other();
		Price otherPrice = PriceMother.other();
		Currency dollar = Currency.getInstance("USD");
		return Stream.of(
				change("all the data", UpdateProductRequestMother.from(otherName, otherDescription, otherPrice),
						otherName, otherDescription, otherPrice),
				change("only the name", onlyName(otherName.value()),
						otherName, description, price),
				change("only the description", onlyDescription(otherDescription.value()),
						name, otherDescription, price),
				change("only the amount of the price", onlyAmount(new BigDecimal("60.00")),
						name, description, PriceMother.of("60.00", MoneyMother.euro())),
				change("only the currency of the price", onlyCurrency(dollar),
						name, description, PriceMother.of("12.50", dollar)));
	}

	@Test
	void keepsADiscontinuedProductDiscontinued() {
		// Given a discontinued product
		Product product = storedProduct(ProductMother.discontinued());
		UUID id = product.id().value();

		// When it is updated
		ProductResponse response = answered(update(id, "\"0\"", UpdateProductRequestMother.other()), "\"1\"");

		// Then it has the new data and is still discontinued
		Product stored = stored(id);
		assertStoredAsUpdated(product, ProductNameMother.other(), DescriptionMother.other(), PriceMother.other(),
				stored);
		assertRepresents(stored, response);
	}

	@Test
	void answersTheProductUnchangedWhenTheSameDataIsSentAgain() {
		// Given a product that was updated, and a client that did not get the response
		UUID id = storedProduct(ProductMother.random()).id().value();
		UpdateProductRequest request = UpdateProductRequestMother.other();
		update(id, "\"0\"", request).expectStatus().isOk();

		// When it sends the same request again, with the ETag it read before
		// Then nothing changes: the product is answered as it is stored, with its current ETag
		assertAnsweredWithoutChanges(id, "\"0\"", request, "\"1\"");
	}

	@Test
	void answersTheProductUnchangedWhenNothingIsSent() {
		// Given a product
		UUID id = storedProduct(ProductMother.random()).id().value();

		// When it is updated without any data
		// Then nothing changes: the product is answered as it is stored, with its current ETag
		assertAnsweredWithoutChanges(id, "\"0\"", UpdateProductRequestMother.empty(), "\"0\"");
	}

	@ParameterizedTest
	@MethodSource("invalidRequests")
	void rejectsAnInvalidValueNamingIt(UpdateProductRequest request, String expectedCode, String expectedField,
			String expectedDetail) {
		// Given a product with a price of 12.50 EUR
		UUID id = storedProduct(ProductMother.random()).id().value();

		// When it is updated with an invalid value
		// Then the domain rejects it, naming the value, and the product is not changed
		assertRejectedWithoutChanges(id, "\"0\"", request,
				ProblemDetailMother.invalidValue(expectedCode, expectedField, expectedDetail, path(id)));
	}

	static Stream<Arguments> invalidRequests() {
		return Stream.of(
				// Name
				invalid("a blank name", onlyName("   "),
						"value.blank", "name", "name must not be blank"),
				invalid("a name of several lines", onlyName("a\nb"),
						"value.multi-line", "name", "name must be a single line"),
				invalid("a too long name", onlyName("a".repeat(101)),
						"value.too-long", "name", "name must have at most 100 characters, but had 101"),
				// Description
				invalid("a blank description", onlyDescription("   "),
						"value.blank", "description", "description must not be blank"),
				invalid("a too long description", onlyDescription("a".repeat(2001)),
						"value.too-long", "description", "description must have at most 2000 characters, but had 2001"),
				// Price
				invalid("a price of zero", onlyAmount(BigDecimal.ZERO),
						"value.zero", "price", "price must not be zero"),
				invalid("a negative price", onlyAmount(new BigDecimal("-1")),
						"value.negative", "price", "price must not be negative: -1.00"),
				invalid("an amount with more decimals than the current currency", onlyAmount(new BigDecimal("12.505")),
						"value.too-many-decimals", "price", "price must have at most 2 decimals in EUR: 12.505"),
				invalid("a currency without the decimals of the current amount", onlyCurrency(MoneyMother.yen()),
						"value.too-many-decimals", "price", "price must have at most 0 decimals in JPY: 12.50"));
	}

	@Test
	void rejectsAnOutdatedVersion() {
		// Given a product that changed after the client read it
		Product read = storedProduct(ProductMother.random());
		productRepository.save(ProductMother.withPrice(read, PriceMother.other()));

		// When it is updated with the ETag that the client read
		// Then it is rejected as a version conflict, and the product is not changed
		UUID id = read.id().value();
		assertRejectedWithoutChanges(id, "\"0\"", onlyName(ProductNameMother.other().value()),
				ProblemDetailMother.versionConflict(path(id)));
	}

	@Test
	void requiresIfMatch() {
		// Given a product
		UUID id = storedProduct(ProductMother.random()).id().value();

		// When it is updated without If-Match
		// Then it is rejected, naming the header, and the product is not changed
		assertRejectedWithoutChanges(id, null, UpdateProductRequestMother.other(),
				ProblemDetailMother.ifMatchRequired(path(id)));
	}

	@Test
	void rejectsAnIfMatchThatIsNotTheETagOfAVersion() {
		// Given a product
		UUID id = storedProduct(ProductMother.random()).id().value();

		// When it is updated with a weak ETag
		// Then it is rejected, naming the header, and the product is not changed
		assertRejectedWithoutChanges(id, "W/\"0\"", UpdateProductRequestMother.other(),
				ProblemDetailMother.invalidIfMatch("W/\"0\"", path(id)));
	}

	@Test
	void rejectsAProductThatDoesNotExist() {
		// Given the id of a product that does not exist
		UUID id = ProductIdMother.validValue();

		// When it is updated
		ResponseSpec response = update(id, "\"0\"", UpdateProductRequestMother.other());

		// Then it is not found, naming the product
		assertAnswers(ProductProblemDetailMother.notFound(id, path(id)), response);
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of products are
		UUID id = ProductIdMother.nonVersion4Value();

		// When the product with that id is updated
		ResponseSpec response = update(id, "\"0\"", UpdateProductRequestMother.other());

		// Then it is rejected, naming the variable of the path
		assertAnswers(ProductProblemDetailMother.idNotVersion4(id, path(id)), response);
	}

	/** Updates the product, sending {@code If-Match} only if it is not {@code null}. */
	private ResponseSpec update(UUID id, String ifMatch, UpdateProductRequest request) {
		RequestBodySpec spec = client.patch()
				.uri(path(id))
				.contentType(MediaType.APPLICATION_JSON);
		if (ifMatch != null) {
			spec.header("If-Match", ifMatch);
		}
		return spec.body(request).exchange();
	}

	private static ProductResponse answered(ResponseSpec response, String eTag) {
		return response
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", eTag)
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(ProductResponse.class)
				.returnResult()
				.getResponseBody();
	}

	/** The product is answered as it was, with its current ETag, without storing or publishing anything. */
	private void assertAnsweredWithoutChanges(UUID id, String ifMatch, UpdateProductRequest request, String eTag) {
		Product before = stored(id);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		ProductResponse response = answered(update(id, ifMatch, request), eTag);

		assertRepresents(before, response);
		assertSameState(before, stored(id));
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	/** The request is rejected with the problem, and the product stays as it was, without new events. */
	private void assertRejectedWithoutChanges(UUID id, String ifMatch, UpdateProductRequest request,
			ProblemDetail expected) {
		Product before = stored(id);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		assertAnswers(expected, update(id, ifMatch, request));

		assertSameState(before, stored(id));
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	private static String path(UUID id) {
		return PRODUCTS + id;
	}

	/** Stores the product as a new one, at version 0, and reads it back. */
	private Product storedProduct(Product product) {
		productRepository.save(ProductMother.withVersion(product, null));
		return stored(product.id().value());
	}

	private Product stored(UUID id) {
		return productQueryRepository.findById(ProductId.of(id)).orElseThrow();
	}

	private static Arguments change(String scenario, UpdateProductRequest request, ProductName name,
			Description description, Price price) {
		return arguments(named(scenario, request), name, description, price);
	}

	private static Arguments invalid(String scenario, UpdateProductRequest request, String code, String field,
			String detail) {
		return arguments(named(scenario, request), code, field, detail);
	}

}

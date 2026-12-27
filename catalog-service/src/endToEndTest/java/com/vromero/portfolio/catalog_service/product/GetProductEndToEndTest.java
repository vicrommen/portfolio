package com.vromero.portfolio.catalog_service.product;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertRepresents;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.catalog_service.AbstractEndToEndTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.ProductProblemDetailMother;

/**
 * Use case: a client gets a product, {@code GET /api/v1/products/{id}} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the product answered with its ETag, whatever its status, the
 * {@code 304} of a client that already has its current version, and a product that does not exist. The
 * products are stored directly, in the status that each test needs.
 */
class GetProductEndToEndTest extends AbstractEndToEndTest {

	private static final String PRODUCTS = "/api/v1/products/";

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@ParameterizedTest
	@EnumSource(ProductStatus.class)
	void answersTheProductInAnyStatusWithItsETag(ProductStatus status) {
		// Given a product in the status
		Product stored = storedProduct(status);

		// When it is requested
		ResponseSpec response = get(stored.id().value());

		// Then it is answered as stored, with its ETag
		assertAnswersProduct(stored, "\"0\"", response);
	}

	@Test
	void answersNotModifiedWhenTheClientHasTheCurrentVersion() {
		// Given a product already read by the client, with its ETag
		Product stored = storedProduct(ProductStatus.AVAILABLE);

		// When it is requested again with that ETag
		// Then it is answered as not modified, with its ETag and without a body
		getIfNoneMatch(stored.id().value(), "\"0\"")
				.expectStatus().isNotModified()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody().isEmpty();
	}

	@Test
	void answersTheProductWhenTheClientHasAnOutdatedVersion() {
		// Given a product that changed after the client read it
		Product read = storedProduct(ProductStatus.AVAILABLE);
		productRepository.save(ProductMother.withPrice(read, PriceMother.other()));
		Product current = productQueryRepository.findById(read.id()).orElseThrow();

		// When it is requested with the ETag that the client read
		ResponseSpec response = getIfNoneMatch(read.id().value(), "\"0\"");

		// Then the current product is answered, with its new ETag
		assertAnswersProduct(current, "\"1\"", response);
	}

	@Test
	void rejectsAProductThatDoesNotExist() {
		// Given the id of a product that does not exist
		UUID id = ProductIdMother.validValue();

		// When it is requested
		ResponseSpec response = get(id);

		// Then it is not found, naming the product
		assertAnswers(ProductProblemDetailMother.notFound(id, PRODUCTS + id), response);
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of products are
		UUID id = ProductIdMother.nonVersion4Value();

		// When the product is requested with it
		ResponseSpec response = get(id);

		// Then it is rejected, naming the variable of the path
		assertAnswers(ProductProblemDetailMother.idNotVersion4(id, PRODUCTS + id), response);
	}

	private ResponseSpec get(UUID id) {
		return client.get().uri(PRODUCTS + id).exchange();
	}

	private ResponseSpec getIfNoneMatch(UUID id, String eTag) {
		return client.get().uri(PRODUCTS + id).header("If-None-Match", eTag).exchange();
	}

	private static void assertAnswersProduct(Product expected, String eTag, ResponseSpec response) {
		ProductResponse body = response
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", eTag)
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(ProductResponse.class)
				.returnResult()
				.getResponseBody();
		assertRepresents(expected, body);
	}

	/** Stores a new product in the given status and reads it back, as it is stored. */
	private Product storedProduct(ProductStatus status) {
		Product product = ProductMother.withVersion(ProductMother.withStatus(ProductMother.random(), status), null);
		productRepository.save(product);
		return productQueryRepository.findById(product.id()).orElseThrow();
	}

}

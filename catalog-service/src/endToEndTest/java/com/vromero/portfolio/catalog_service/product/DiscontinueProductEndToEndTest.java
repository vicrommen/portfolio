package com.vromero.portfolio.catalog_service.product;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameState;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertStoredAsDiscontinued;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertRepresents;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertPublishedAsDiscontinued;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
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
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.ProductProblemDetailMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Use case: a product is withdrawn from the catalog, {@code POST /api/v1/products/{id}/discontinue}
 * (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the product answered with its new ETag and stored as
 * discontinued, the event it publishes, a repeated request, and the errors of {@code If-Match} and of
 * the product, which change and publish nothing. The products are stored directly.
 */
class DiscontinueProductEndToEndTest extends AbstractEndToEndTest {

	private static final String PRODUCTS = "/api/v1/products/";

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@Test
	void storesTheProductAsDiscontinuedAndAnswersItWithItsNewETag() {
		// Given an available product, read by the client with its ETag
		Product product = availableProduct();
		UUID id = product.id().value();
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When it is discontinued
		ProductResponse response = answered(discontinue(id, "\"0\""), "\"1\"");

		// Then it is stored as discontinued, with the rest of its data as it was
		Product stored = stored(id);
		assertStoredAsDiscontinued(product, stored);

		// And the response is the stored product
		assertRepresents(stored, response);

		// And the event of the product having been discontinued is stored in the outbox, to be published
		assertPublishedAsDiscontinued(stored, events, outboxEventReader.findByAggregateId(id));
	}

	@Test
	void answersTheProductUnchangedWhenItIsDiscontinuedAgain() {
		// Given a product that was discontinued, and a client that did not get the response
		UUID id = availableProduct().id().value();
		discontinue(id, "\"0\"").expectStatus().isOk();
		Product discontinued = stored(id);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When it sends the same request again, with the ETag it read before
		ProductResponse response = answered(discontinue(id, "\"0\""), "\"1\"");

		// Then nothing changes: the product is answered as it is stored, with its current ETag
		assertSameState(discontinued, stored(id));
		assertRepresents(discontinued, response);

		// And no event is published
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	@Test
	void rejectsAnOutdatedVersion() {
		// Given a product that changed after the client read it
		Product read = availableProduct();
		productRepository.save(ProductMother.withPrice(read, PriceMother.other()));

		// When it is discontinued with the ETag that the client read
		// Then it is rejected as a version conflict, and the product is not changed
		UUID id = read.id().value();
		assertRejectedWithoutChanges(id, "\"0\"", ProblemDetailMother.versionConflict(path(id)));
	}

	@Test
	void requiresIfMatch() {
		// Given an available product
		UUID id = availableProduct().id().value();

		// When it is discontinued without If-Match
		// Then it is rejected, naming the header, and the product is not changed
		assertRejectedWithoutChanges(id, null, ProblemDetailMother.ifMatchRequired(path(id)));
	}

	@Test
	void rejectsAnIfMatchThatIsNotTheETagOfAVersion() {
		// Given an available product
		UUID id = availableProduct().id().value();

		// When it is discontinued with a weak ETag
		// Then it is rejected, naming the header, and the product is not changed
		assertRejectedWithoutChanges(id, "W/\"0\"", ProblemDetailMother.invalidIfMatch("W/\"0\"", path(id)));
	}

	@Test
	void rejectsAProductThatDoesNotExist() {
		// Given the id of a product that does not exist
		UUID id = ProductIdMother.validValue();

		// When it is discontinued
		ResponseSpec response = discontinue(id, "\"0\"");

		// Then it is not found, naming the product
		assertAnswers(ProductProblemDetailMother.notFound(id, path(id)), response);
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of products are
		UUID id = ProductIdMother.nonVersion4Value();

		// When the product with that id is discontinued
		ResponseSpec response = discontinue(id, "\"0\"");

		// Then it is rejected, naming the variable of the path
		assertAnswers(ProductProblemDetailMother.idNotVersion4(id, path(id)), response);
	}

	/** Discontinues the product, sending {@code If-Match} only if it is not {@code null}. */
	private ResponseSpec discontinue(UUID id, String ifMatch) {
		RequestBodySpec request = client.post().uri(path(id));
		if (ifMatch != null) {
			request.header("If-Match", ifMatch);
		}
		return request.exchange();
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

	/** The request is rejected with the problem, and the product stays as it was, without new events. */
	private void assertRejectedWithoutChanges(UUID id, String ifMatch, ProblemDetail expected) {
		Product before = stored(id);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		assertAnswers(expected, discontinue(id, ifMatch));

		assertSameState(before, stored(id));
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	private static String path(UUID id) {
		return PRODUCTS + id + "/discontinue";
	}

	/** Stores a new available product, at version 0, and reads it back. */
	private Product availableProduct() {
		Product product = ProductMother.withVersion(ProductMother.random(), null);
		productRepository.save(product);
		return stored(product.id().value());
	}

	private Product stored(UUID id) {
		return productQueryRepository.findById(ProductId.of(id)).orElseThrow();
	}

}

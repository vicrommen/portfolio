package com.vromero.portfolio.inventory_service.stock;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest.StockResponseAssertions.assertRepresents;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponse;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.api.rest.StockProblemDetailMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Use case: a client gets the stock of a product, {@code GET /api/v1/stocks/{productId}} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the stock answered with its ETag, the {@code 304} of a client
 * that already has its current version, and a product without a stock. The stocks are stored directly,
 * since no endpoint registers them.
 */
class GetStockEndToEndTest extends AbstractEndToEndTest {

	private static final String STOCKS = "/api/v1/stocks/";

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Test
	void answersTheStockWithItsETag() {
		// Given a stock
		Stock stored = storedStock();

		// When it is requested
		ResponseSpec response = get(stored.id().value());

		// Then it is answered as stored, with its ETag
		assertAnswersStock(stored, "\"0\"", response);
	}

	@Test
	void answersOnlyTheUnitsThatAreNotReserved() {
		// Given a stock of 10 units, 3 of them reserved
		Stock stock = StockMother.withVersion(StockMother.withUnits(StockMother.random(), 10, 3), null);
		stockRepository.save(stock);

		// When it is requested
		ResponseSpec response = get(stock.id().value());

		// Then its quantity is the 7 available, and the reserved ones are not mentioned
		response.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.quantity").isEqualTo(7)
				.jsonPath("$.reserved").doesNotExist();
	}

	@Test
	void answersNotModifiedWhenTheClientHasTheCurrentVersion() {
		// Given a stock already read by the client, with its ETag
		Stock stored = storedStock();

		// When it is requested again with that ETag
		// Then it is answered as not modified, with its ETag and without a body
		getIfNoneMatch(stored.id().value(), "\"0\"")
				.expectStatus().isNotModified()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody().isEmpty();
	}

	@Test
	void answersTheStockWhenTheClientHasAnOutdatedVersion() {
		// Given a stock that changed after the client read it
		Stock read = storedStock();
		stockRepository.save(StockMother.withQuantity(read, QuantityMother.of(read.quantity().value() + 1)));
		Stock current = stockQueryRepository.findById(read.id()).orElseThrow();

		// When it is requested with the ETag that the client read
		ResponseSpec response = getIfNoneMatch(read.id().value(), "\"0\"");

		// Then the current stock is answered, with its new ETag
		assertAnswersStock(current, "\"1\"", response);
	}

	@Test
	void rejectsAProductWithoutAStock() {
		// Given the id of a product that has no stock
		UUID productId = ProductIdMother.validValue();

		// When its stock is requested
		ResponseSpec response = get(productId);

		// Then it is not found, naming the product
		assertAnswers(StockProblemDetailMother.notFound(productId, STOCKS + productId), response);
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of products are
		UUID productId = ProductIdMother.nonVersion4Value();

		// When the stock is requested with it
		ResponseSpec response = get(productId);

		// Then it is rejected, naming the variable of the path
		assertAnswers(ProblemDetailMother.notVersion4Uuid("productId", productId, STOCKS + productId), response);
	}

	private ResponseSpec get(UUID productId) {
		return client.get().uri(STOCKS + productId).exchange();
	}

	private ResponseSpec getIfNoneMatch(UUID productId, String eTag) {
		return client.get().uri(STOCKS + productId).header("If-None-Match", eTag).exchange();
	}

	private static void assertAnswersStock(Stock expected, String eTag, ResponseSpec response) {
		StockResponse body = response
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", eTag)
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(StockResponse.class)
				.returnResult()
				.getResponseBody();
		assertRepresents(expected, body);
	}

	/** Stores a new stock and reads it back, as it is stored. */
	private Stock storedStock() {
		Stock stock = StockMother.withVersion(StockMother.random(), null);
		stockRepository.save(stock);
		return stockQueryRepository.findById(stock.id()).orElseThrow();
	}

}

package com.vromero.portfolio.inventory_service.adjustment;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAsApplied;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.api.rest.AdjustmentResponseAssertions.assertRepresents;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertPublishedAsApplied;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsAdjusted;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient.RequestBodySpec;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.AdjustmentResponse;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust.AdjustStocksChangeRequest;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust.AdjustStocksRequest;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.AdjustmentProblemDetailMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.adjust.AdjustStocksChangeRequestMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.adjust.AdjustStocksRequestMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.api.rest.StockProblemDetailMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Use case: the stocks of several products are adjusted, {@code POST /api/v1/stocks/adjustments}
 * (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the adjustment answered and stored, with its event and its stocks,
 * a repeated operation, also a simultaneous one, all the adjustments or none, and every rejection. The
 * stocks are stored directly, since no endpoint registers them.
 */
class AdjustStocksEndToEndTest extends AbstractEndToEndTest {

	private static final String ADJUSTMENTS = "/api/v1/stocks/adjustments";

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Autowired
	private AdjustmentQueryRepository adjustmentQueryRepository;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void adjustsTheStockOfAProductAndAnswersTheAdjustment() {
		// Given a stock of 3 units
		Stock stock = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();

		// When 5 units enter
		AdjustmentResponse response = adjusted(key, change(stock, 5));

		// Then it is stored with 8 units
		Stock stored = stored(stock);
		assertStoredAsAdjusted(stock, 8, stored);

		// And the adjustment is stored, with the key as its id, answered as stored, and its event published
		assertRepresents(storedAdjustment(key), response);
		assertAdjustmentStoredAndPublished(key, Map.of(stock.id(), 5), stored);
	}

	@Test
	void adjustsTheStocksOfSeveralProductsAndAnswersASingleAdjustment() {
		// Given two stocks of 3 units
		List<Stock> stocks = storedStocksSortedByProduct(3);
		Stock first = stocks.getFirst();
		Stock second = stocks.getLast();
		UUID key = AdjustmentIdMother.validValue();

		// When every unit of the second one leaves and one unit enters the first one, in that order
		AdjustmentResponse response = adjusted(key, change(second, -3), change(first, 1));

		// Then both are stored
		Stock storedFirst = stored(first);
		Stock storedSecond = stored(second);
		assertStoredAsAdjusted(first, 4, storedFirst);
		assertStoredAsAdjusted(second, 0, storedSecond);

		// And a single adjustment is stored and answered, with a single event, with the changes of both
		assertRepresents(storedAdjustment(key), response);
		assertAdjustmentStoredAndPublished(key, Map.of(first.id(), 1, second.id(), -3), storedFirst);
	}

	@Test
	void changesNothingWhenTheSameRequestIsRepeated() {
		// Given an adjustment that left a stock without units, and a client that did not get the response
		Stock stock = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();
		adjusted(key, change(stock, -3));
		Stock afterFirst = stored(stock);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(key);

		// When it sends the same request again, with the same key
		AdjustmentResponse response = adjusted(key, change(stock, -3));

		// Then it is not rejected for lack of units: the stock is unchanged, and the first adjustment is answered
		assertSameState(afterFirst, stored(stock));
		assertRepresents(storedAdjustment(key), response);

		// And no event is published
		assertNothingPublished(events, outboxEventReader.findByAggregateId(key));
	}

	@Test
	void appliesTheSameRequestOnceWhenItIsSentTwiceAtTheSameTime() {
		// Given a stock of 3 units
		Stock stock = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();

		// When the same request is sent twice at the same time
		List<AdjustmentResponse> responses = atTheSameTime(stock, () -> adjusted(key, change(stock, 5)),
				() -> adjusted(key, change(stock, 5)));

		// Then it is applied once, and both get the same answer
		Stock stored = stored(stock);
		assertStoredAsAdjusted(stock, 8, stored);
		assertThat(responses).hasSize(2).allSatisfy(response -> assertRepresents(storedAdjustment(key), response));
		assertAdjustmentStoredAndPublished(key, Map.of(stock.id(), 5), stored);
	}

	@Test
	void appliesEveryOperationSentAtTheSameTime() {
		// Given a stock of 3 units
		Stock stock = storedStock(3);

		// When two operations on it are sent at the same time, each one with its key
		atTheSameTime(stock, () -> adjusted(AdjustmentIdMother.validValue(), change(stock, 5)),
				() -> adjusted(AdjustmentIdMother.validValue(), change(stock, -2)));

		// Then none of them is rejected or lost
		assertThat(stored(stock).quantity().value()).isEqualTo(6);
	}

	@Test
	void rejectsAKeyAlreadyUsedWithOtherUnits() {
		// Given an adjustment of 5 units
		Stock stock = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();
		adjusted(key, change(stock, 5));
		Stock afterFirst = stored(stock);

		// When its key is used for an adjustment of 6
		ResponseSpec response = adjust(key.toString(), AdjustStocksRequestMother.of(change(stock, 6)));

		// Then it is rejected as a conflict, and the stock is not changed
		assertAnswers(AdjustmentProblemDetailMother.conflictingMovement(key, ADJUSTMENTS), response);
		assertSameState(afterFirst, stored(stock));
	}

	@Test
	void rejectsAKeyAlreadyUsedWithFewerProducts() {
		// Given an adjustment of a product
		Stock stock = storedStock(3);
		Stock another = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();
		adjusted(key, change(stock, 5));

		// When its key is used for an adjustment of that product and another one
		ResponseSpec response = adjust(key.toString(),
				AdjustStocksRequestMother.of(change(stock, 5), change(another, 5)));

		// Then it is rejected as a conflict, and the other stock is not changed
		assertAnswers(AdjustmentProblemDetailMother.conflictingMovement(key, ADJUSTMENTS), response);
		assertSameState(another, stored(another));
	}

	@Test
	void adjustsNoneWhenOneHasNotEnoughUnits() {
		// Given two stocks of 3 units
		List<Stock> stocks = storedStocksSortedByProduct(3);
		Stock enough = stocks.getFirst();
		Stock insufficient = stocks.getLast();
		UUID key = AdjustmentIdMother.validValue();

		// When 3 units of the first one leave, and 4 of the second one
		ResponseSpec response = adjust(key.toString(),
				AdjustStocksRequestMother.of(change(enough, -3), change(insufficient, -4)));

		// Then it is rejected, naming the second one, and none of them is changed
		assertAnswers(AdjustmentProblemDetailMother.insufficient(insufficient.id().value(), 3, -4, ADJUSTMENTS), response);
		assertNotAdjusted(enough, key);
		assertNotAdjusted(insufficient, key);
	}

	@Test
	void rejectsMoreUnitsThanAStockCanHold() {
		// Given a stock with the maximum of units
		Stock stock = storedStock(Integer.MAX_VALUE);
		UUID key = AdjustmentIdMother.validValue();

		// When one more enters
		ResponseSpec response = adjust(key.toString(), AdjustStocksRequestMother.of(change(stock, 1)));

		// Then it is rejected, and the stock is not changed
		assertAnswers(AdjustmentProblemDetailMother.limitExceeded(stock.id().value(), Integer.MAX_VALUE, 1, ADJUSTMENTS),
				response);
		assertNotAdjusted(stock, key);
	}

	@Test
	void adjustsNoneWhenAProductHasNoStock() {
		// Given a stock, and a product without one
		Stock stock = storedStock(3);
		UUID unknown = ProductIdMother.validValue();
		UUID key = AdjustmentIdMother.validValue();

		// When both are adjusted
		ResponseSpec response = adjust(key.toString(), AdjustStocksRequestMother.of(change(stock, 5),
				AdjustStocksChangeRequestMother.withProductId(AdjustStocksChangeRequestMother.random(), unknown)));

		// Then the product without stock is not found, and the stock is not changed
		assertAnswers(StockProblemDetailMother.notFound(unknown, ADJUSTMENTS), response);
		assertNotAdjusted(stock, key);
	}

	@Test
	void answersThatItCanBeRetriedWhenTheStockStaysLocked() {
		// Given a stock locked by another transaction for longer than an adjustment can last
		Stock stock = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();

		// When it is adjusted
		ResponseSpec response = whileLocked(stock,
				() -> adjust(key.toString(), AdjustStocksRequestMother.of(change(stock, 5))));

		// Then it is answered as a timeout, and the stock is not changed
		assertAnswers(ProblemDetailMother.timeout(ADJUSTMENTS), response);
		assertNotAdjusted(stock, key);

		// And the same request is applied once the stock is free
		adjusted(key, change(stock, 5));
		assertStoredAsAdjusted(stock, 8, stored(stock));
	}

	@ParameterizedTest
	@MethodSource("invalidRequests")
	void rejectsAnInvalidRequestNamingItsWrongPart(AdjustStocksRequest request, String expectedCode,
			String expectedField, String expectedReason) {
		// When stocks are adjusted by a request with a missing or invalid part
		ResponseSpec response = adjust(AdjustmentIdMother.validValue().toString(), request);

		// Then it is rejected, naming that part
		assertAnswers(ProblemDetailMother.ofField(HttpStatus.BAD_REQUEST, expectedCode, expectedField,
				expectedField + " " + expectedReason, ADJUSTMENTS), response);
	}

	static Stream<Arguments> invalidRequests() {
		AdjustStocksChangeRequest valid = AdjustStocksChangeRequestMother.random();
		UUID nonVersion4 = ProductIdMother.nonVersion4Value();
		return Stream.of(
				arguments(named("no adjustments", AdjustStocksRequestMother.withoutAdjustments()),
						"value.required", "adjustments", "must not be null"),
				arguments(named("an empty list", AdjustStocksRequestMother.of()),
						"value.empty", "adjustments", "must not be empty"),
				arguments(named("a null adjustment", AdjustStocksRequestMother.of(valid, null)),
						"value.required", "adjustments.productId", "must not be null"),
				arguments(named("no product", second(valid, null, 5)),
						"value.required", "adjustments.productId", "must not be null"),
				arguments(named("a product id that is not of version 4", second(valid, nonVersion4, 5)),
						"value.invalid-uuid", "adjustments.productId",
						"must be a version 4 UUID, but was version " + nonVersion4.version() + ": " + nonVersion4),
				arguments(named("no change", second(valid, ProductIdMother.validValue(), null)),
						"value.required", "adjustments.change", "must not be null"),
				arguments(named("a change of zero units", second(valid, ProductIdMother.validValue(), 0)),
						"value.zero", "adjustments.change", "must not be zero"));
	}

	@Test
	void rejectsARepeatedProduct() {
		// Given a stock
		Stock stock = storedStock(3);
		UUID key = AdjustmentIdMother.validValue();

		// When it is adjusted twice in the same request
		ResponseSpec response = adjust(key.toString(),
				AdjustStocksRequestMother.of(change(stock, 5), change(stock, -1)));

		// Then it is rejected, naming the product, and the stock is not changed
		assertAnswers(AdjustmentProblemDetailMother.repeatedProduct(stock.id().value(), ADJUSTMENTS), response);
		assertNotAdjusted(stock, key);
	}

	@Test
	void requiresAnIdempotencyKey() {
		// When stocks are adjusted without Idempotency-Key
		// Then it is rejected, naming the header
		assertAnswers(ProblemDetailMother.idempotencyKeyRequired(ADJUSTMENTS),
				adjust(null, AdjustStocksRequestMother.random()));
	}

	@Test
	void rejectsAnIdempotencyKeyThatIsNotAUuid() {
		// When stocks are adjusted with an Idempotency-Key that is not a UUID
		// Then it is rejected, naming the header
		assertAnswers(ProblemDetailMother.invalidIdempotencyKey("order-42", ADJUSTMENTS),
				adjust("order-42", AdjustStocksRequestMother.random()));
	}

	@Test
	void rejectsAnIdempotencyKeyThatIsNotOfVersion4NamingTheHeader() {
		// Given a UUID that is not of version 4, as the ids of adjustments are
		UUID key = AdjustmentIdMother.nonVersion4Value();

		// When stocks are adjusted with it
		// Then it is rejected, naming the header
		assertAnswers(ProblemDetailMother.notVersion4Uuid("Idempotency-Key", key, ADJUSTMENTS),
				adjust(key.toString(), AdjustStocksRequestMother.random()));
	}

	/** Sends the request with the given key, or without one if it is {@code null}. */
	private ResponseSpec adjust(String key, AdjustStocksRequest request) {
		RequestBodySpec spec = client.post()
				.uri(ADJUSTMENTS)
				.contentType(MediaType.APPLICATION_JSON);
		if (key != null) {
			spec.header("Idempotency-Key", key);
		}
		return spec.body(request).exchange();
	}

	/** The answer to an adjustment that is accepted: {@code 200 OK}, as JSON and with the ETag of a new adjustment. */
	private AdjustmentResponse adjusted(UUID key, AdjustStocksChangeRequest... changes) {
		return adjust(key.toString(), AdjustStocksRequestMother.of(changes))
				.expectStatus().isOk()
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody(AdjustmentResponse.class)
				.returnResult()
				.getResponseBody();
	}

	private static AdjustStocksChangeRequest change(Stock stock, int change) {
		return AdjustStocksChangeRequestMother.from(stock.id(), QuantityChange.of(change));
	}

	/** A request whose first adjustment is valid, and the second one has the given parts. */
	private static AdjustStocksRequest second(AdjustStocksChangeRequest first, UUID productId, Integer change) {
		return AdjustStocksRequestMother.of(first, new AdjustStocksChangeRequest(productId, change));
	}

	private Stock storedStock(int units) {
		return stockRepository.save(StockMother.withVersion(
				StockMother.withQuantity(StockMother.random(), QuantityMother.of(units)), null));
	}

	/** Two stored stocks in the order in which they are adjusted, the one of the id of their products. */
	private List<Stock> storedStocksSortedByProduct(int units) {
		return Stream.of(storedStock(units), storedStock(units))
				.sorted(Comparator.comparing(stock -> stock.id().toString()))
				.toList();
	}

	private Stock stored(Stock stock) {
		return stockQueryRepository.findById(stock.id()).orElseThrow();
	}

	private Adjustment storedAdjustment(UUID key) {
		return adjustmentQueryRepository.findById(AdjustmentId.of(key)).orElseThrow();
	}

	/** The adjustment with the key as its id is stored, when the stock was updated, and published only once. */
	private void assertAdjustmentStoredAndPublished(UUID key, Map<ProductId, Integer> changes, Stock stored) {
		Adjustment adjustment = storedAdjustment(key);
		assertStoredAsApplied(AdjustmentMother.changesOf(changes), stored.updatedAt().value(), adjustment);
		assertPublishedAsApplied(adjustment, changes, outboxEventReader.findByAggregateId(key));
	}

	/** The stock is as it was first stored, and there is no adjustment with that key nor any event of it. */
	private void assertNotAdjusted(Stock stock, UUID key) {
		assertSameState(stock, stored(stock));
		assertThat(adjustmentQueryRepository.findById(AdjustmentId.of(key))).isEmpty();
		assertNothingPublished(List.of(), outboxEventReader.findByAggregateId(key));
	}

	/** Runs the action while another transaction has the stock locked. */
	private <T> T whileLocked(Stock stock, Supplier<T> action) {
		return new TransactionTemplate(transactionManager).execute(status -> {
			stockQueryRepository.findByIdsForUpdate(Set.of(stock.id()));
			return action.get();
		});
	}

	/**
	 * The answers to two requests that are really simultaneous: the stock is locked until both wait for it,
	 * so that none of them ends before the other one starts.
	 */
	private List<AdjustmentResponse> atTheSameTime(Stock stock, Supplier<AdjustmentResponse> first,
			Supplier<AdjustmentResponse> second) {
		List<CompletableFuture<AdjustmentResponse>> requests = whileLocked(stock, () -> {
			List<CompletableFuture<AdjustmentResponse>> sent = List.of(CompletableFuture.supplyAsync(first),
					CompletableFuture.supplyAsync(second));
			waitForLockedTransactions(sent.size());
			return sent;
		});
		return requests.stream().map(CompletableFuture::join).toList();
	}

	/** Waits until that many transactions wait for a lock of the database. */
	private void waitForLockedTransactions(int expected) {
		Instant deadline = Instant.now().plus(Duration.ofSeconds(5));
		while (jdbcTemplate.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) < expected) {
			assertThat(Instant.now()).as("moment when " + expected + " transactions wait for a lock").isBefore(deadline);
			try {
				Thread.sleep(10);
			}
			catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException(exception);
			}
		}
	}

}

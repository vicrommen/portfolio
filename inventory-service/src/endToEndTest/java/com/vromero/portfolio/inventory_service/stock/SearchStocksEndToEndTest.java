package com.vromero.portfolio.inventory_service.stock;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest.StockResponseAssertions.assertAnswersPage;
import static com.vromero.portfolio.inventory_service.utils.mothers.stock.api.rest.StockProblemDetailMother.searchWithInvalidFormat;
import static com.vromero.portfolio.inventory_service.utils.mothers.stock.api.rest.StockProblemDetailMother.searchWithInvalidValue;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static com.vromero.portfolio.shared_kernel.utils.mothers.criteria.PageMother.firstWithAll;
import static com.vromero.portfolio.shared_kernel.utils.mothers.criteria.PageMother.withItems;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Use case: a client searches stocks, {@code GET /api/v1/stocks} (ADR-0051).
 * <p>
 * The stocks are stored directly, since no endpoint registers them, and the database is emptied before
 * each test, so that a search finds only the stocks of its test (ADR-0052).
 * <p>
 * Most searches run against the same stocks, {@link #A} to {@link #F}, designed so that every case
 * leaves some of them out. The ids of their products are numbered after their letter, so a search
 * without sorts answers them in that order.
 */
class SearchStocksEndToEndTest extends AbstractEndToEndTest {

	private static final String STOCKS = "/api/v1/stocks";

	private static final int DEFAULT_SIZE = 20;

	private static final Instant ONE_HOUR_AGO = InstantMother.hoursBeforePast(1);

	private static final Instant TWO_HOURS_AGO = InstantMother.hoursBeforePast(2);

	private static final Instant THREE_HOURS_AGO = InstantMother.hoursBeforePast(3);

	// The stocks A to F: number of the product, name, quantity, creation and update moments.
	private static final Stock A = stock(1, "Running shoes", 0, THREE_HOURS_AGO, THREE_HOURS_AGO);

	private static final Stock B = stock(2, "Trail running shoes", 5, TWO_HOURS_AGO, ONE_HOUR_AGO);

	private static final Stock C = stock(3, "Backpack", 10, ONE_HOUR_AGO, ONE_HOUR_AGO);

	private static final Stock D = stock(4, "Hiking shoes", 5, TWO_HOURS_AGO, TWO_HOURS_AGO);

	private static final Stock E = stock(5, "Backpack", 20, ONE_HOUR_AGO, ONE_HOUR_AGO);

	private static final Stock F = stock(6, "Tent", 10, THREE_HOURS_AGO, TWO_HOURS_AGO);

	private static final List<Stock> STOCKS_A_TO_F = List.of(A, B, C, D, E, F);

	/** The order in which the database sorts ids: by their bytes, which is the order of their text. */
	private static final Comparator<Stock> BY_ID = Comparator.comparing(stock -> stock.id().value().toString());

	@Autowired
	private StockRepository stockRepository;

	@BeforeEach
	void startWithAnEmptyDatabase() {
		emptyTheDatabase();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void answersThePageOfTheStocksThatMeetTheCriteria(String query, Page<Stock> expected) {
		// Given the stocks A to F
		STOCKS_A_TO_F.forEach(this::store);

		// When they are searched with the query string
		ResponseSpec response = search(query);

		// Then the expected page is answered
		assertAnswersPage(expected, response);
	}

	static Stream<Arguments> answersThePageOfTheStocksThatMeetTheCriteria() {
		return Stream.of(
				searching(
						"no criteria: the first page of the default size, by product id",
						"",
						firstWithAll(DEFAULT_SIZE, A, B, C, D, E, F)),

				searching(
						"product equal to one",
						"productId[eq]=" + B.id(),
						firstWithAll(DEFAULT_SIZE, B)),
				searching(
						"product in a list, repeating the parameter",
						"productId[in]=" + E.id() + "&productId[in]=" + A.id(),
						firstWithAll(DEFAULT_SIZE, A, E)),

				searching(
						"product name equal to one, ignoring case",
						"productName[eq]=running SHOES",
						firstWithAll(DEFAULT_SIZE, A)),
				searching(
						"product name that contains a text, ignoring case",
						"productName[contains]=SHOES",
						firstWithAll(DEFAULT_SIZE, A, B, D)),

				searching(
						"quantity equal to one",
						"quantity[eq]=5",
						firstWithAll(DEFAULT_SIZE, B, D)),
				searching(
						"quantity greater than one",
						"quantity[gt]=5",
						firstWithAll(DEFAULT_SIZE, C, E, F)),
				searching(
						"quantity greater than or equal to one",
						"quantity[gte]=5",
						firstWithAll(DEFAULT_SIZE, B, C, D, E, F)),
				searching(
						"quantity less than one",
						"quantity[lt]=10",
						firstWithAll(DEFAULT_SIZE, A, B, D)),
				searching(
						"quantity less than or equal to one",
						"quantity[lte]=10",
						firstWithAll(DEFAULT_SIZE, A, B, C, D, F)),
				searching(
						"quantity between two, separated by a comma",
						"quantity[between]=5,10",
						firstWithAll(DEFAULT_SIZE, B, C, D, F)),

				searching(
						"created after a moment",
						"createdAt[gt]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, C, E)),
				searching(
						"created at or after a moment",
						"createdAt[gte]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, B, C, D, E)),
				searching(
						"created before a moment",
						"createdAt[lt]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A, F)),
				searching(
						"created at or before a moment",
						"createdAt[lte]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A, B, D, F)),
				searching(
						"created between two moments, separated by a comma",
						"createdAt[between]=" + TWO_HOURS_AGO + "," + ONE_HOUR_AGO,
						firstWithAll(DEFAULT_SIZE, B, C, D, E)),

				searching(
						"updated after a moment",
						"updatedAt[gt]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, B, C, E)),
				searching(
						"updated at or after a moment",
						"updatedAt[gte]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, B, C, D, E, F)),
				searching(
						"updated before a moment",
						"updatedAt[lt]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A)),
				searching(
						"updated at or before a moment",
						"updatedAt[lte]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A, D, F)),
				searching(
						"updated between two moments, separated by a comma",
						"updatedAt[between]=" + THREE_HOURS_AGO + "," + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A, D, F)),

				searching(
						"several filters, all of them met",
						"productName[contains]=shoes&quantity[gt]=0",
						firstWithAll(DEFAULT_SIZE, B, D)),
				searching(
						"several filters on the same field, all of them met",
						"quantity[gt]=0&quantity[lt]=20",
						firstWithAll(DEFAULT_SIZE, B, C, D, F)),
				searching(
						"no stock meets the filters",
						"productName[eq]=Tent&quantity[eq]=0",
						firstWithAll(DEFAULT_SIZE)),

				searching(
						"sorted ascending by default, ties by product id",
						"sort=quantity",
						firstWithAll(DEFAULT_SIZE, A, B, D, C, F, E)),
				searching(
						"sorted by quantity, ascending",
						"sort=quantity,asc",
						firstWithAll(DEFAULT_SIZE, A, B, D, C, F, E)),
				searching(
						"sorted by quantity, descending, ties by product id",
						"sort=quantity,desc",
						firstWithAll(DEFAULT_SIZE, E, C, F, B, D, A)),
				searching(
						"sorted by product name",
						"sort=productName,asc",
						firstWithAll(DEFAULT_SIZE, C, E, D, A, F, B)),
				searching(
						"sorted by creation moment",
						"sort=createdAt,desc",
						firstWithAll(DEFAULT_SIZE, C, E, B, D, A, F)),
				searching(
						"sorted by update moment",
						"sort=updatedAt,desc",
						firstWithAll(DEFAULT_SIZE, B, C, E, D, F, A)),
				searching(
						"several sorts, in their order",
						"sort=productName,desc&sort=quantity,desc",
						firstWithAll(DEFAULT_SIZE, B, F, A, D, E, C)),

				searching(
						"a page of a size",
						"page=1&size=2",
						withItems(1, 2, 6, C, D)),
				searching(
						"the last page, partial",
						"page=1&size=4",
						withItems(1, 4, 6, E, F)),
				searching(
						"a page after the last one",
						"page=2&size=4",
						withItems(2, 4, 6)),

				searching(
						"filtered and sorted",
						"productName[contains]=shoes&sort=quantity,desc",
						firstWithAll(DEFAULT_SIZE, B, D, A)),
				searching(
						"filtered, sorted and paged",
						"quantity[gt]=0&sort=quantity,desc&page=1&size=2",
						withItems(1, 2, 5, F, B)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void rejectsAnInvalidSearchNamingThePartOfTheQueryString(String query, ProblemDetail expected) {
		// When the stocks are searched with an invalid query string
		ResponseSpec response = search(query);

		// Then it is rejected, naming the parameter as it was sent
		assertAnswers(expected, response);
	}

	static Stream<Arguments> rejectsAnInvalidSearchNamingThePartOfTheQueryString() {
		return Stream.of(
				rejecting(
						"a filter without operator",
						"quantity=5",
						searchWithInvalidFormat("quantity")),
				rejecting(
						"an unknown operator",
						"quantity[like]=5",
						searchWithInvalidFormat("quantity[like]")),
				rejecting(
						"an unknown parameter",
						"color=red",
						searchWithInvalidFormat("color")),
				rejecting(
						"a page that is not a number",
						"page=first",
						searchWithInvalidFormat("page")),
				rejecting(
						"a size that is not a number",
						"size=big",
						searchWithInvalidFormat("size")),
				rejecting(
						"a sort direction that is neither asc nor desc",
						"sort=quantity,up",
						searchWithInvalidFormat("sort")),

				rejecting(
						"a filter on a field that is not searchable",
						"version[eq]=0",
						searchWithInvalidValue("criteria.filter.field-unknown", "version[eq]",
								"version[eq] must be a searchable field, but was version")),
				rejecting(
						"an operator that the product does not support",
						"productId[ne]=1977af23-d1a2-4211-972a-74f7c24323ce",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "productId[ne]",
								"productId[ne] must be one of [EQ, IN], but was NE")),
				rejecting(
						"an operator that the product name does not support",
						"productName[in]=Tent",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "productName[in]",
								"productName[in] must be one of [EQ, CONTAINS], but was IN")),
				rejecting(
						"an operator that the quantity does not support",
						"quantity[ne]=5",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "quantity[ne]",
								"quantity[ne] must be one of [EQ, GT, GTE, LT, LTE, BETWEEN], but was NE")),
				rejecting(
						"an operator that the creation moment does not support",
						"createdAt[eq]=2026-01-01T00:00:00Z",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "createdAt[eq]",
								"createdAt[eq] must be one of [GT, GTE, LT, LTE, BETWEEN], but was EQ")),
				rejecting(
						"an operator that the update moment does not support",
						"updatedAt[eq]=2026-01-01T00:00:00Z",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "updatedAt[eq]",
								"updatedAt[eq] must be one of [GT, GTE, LT, LTE, BETWEEN], but was EQ")),
				rejecting(
						"a filter with fewer values than its operator needs",
						"quantity[between]=5",
						searchWithInvalidValue("criteria.filter.values-count", "quantity[between]",
								"quantity[between] must have 2 values, but had 1")),
				rejecting(
						"a product that is not a UUID",
						"productId[eq]=not-a-uuid",
						searchWithInvalidValue("value.invalid-uuid", "productId[eq]",
								"productId[eq] must be a UUID, but was not-a-uuid")),
				rejecting(
						"a product that is not a version 4 UUID",
						"productId[eq]=1977af23-d1a2-3211-972a-74f7c24323ce",
						searchWithInvalidValue("value.invalid-uuid", "productId[eq]",
								"productId[eq] must be a version 4 UUID, but was version 3: "
										+ "1977af23-d1a2-3211-972a-74f7c24323ce")),
				rejecting(
						"a blank product name",
						"productName[contains]=",
						searchWithInvalidValue("value.blank", "productName[contains]",
								"productName[contains] must not be blank")),
				rejecting(
						"a quantity that is not an integer",
						"quantity[lt]=many",
						searchWithInvalidValue("value.invalid-integer", "quantity[lt]",
								"quantity[lt] must be an integer between -2147483648 and 2147483647, but was many")),
				rejecting(
						"a negative quantity",
						"quantity[lt]=-1",
						searchWithInvalidValue("value.too-small", "quantity[lt]",
								"quantity[lt] must be at least 0, but was -1")),
				rejecting(
						"a creation moment that is not an instant",
						"createdAt[lt]=yesterday",
						searchWithInvalidValue("value.invalid-instant", "createdAt[lt]",
								"createdAt[lt] must be an ISO-8601 instant, such as "
										+ "2026-01-01T00:00:00Z, but was yesterday")),
				rejecting(
						"an update moment that is not an instant",
						"updatedAt[lt]=yesterday",
						searchWithInvalidValue("value.invalid-instant", "updatedAt[lt]",
								"updatedAt[lt] must be an ISO-8601 instant, such as "
										+ "2026-01-01T00:00:00Z, but was yesterday")),
				rejecting(
						"a negative page",
						"page=-1",
						searchWithInvalidValue("criteria.page.negative", "page",
								"page must not be negative: -1")),
				rejecting(
						"a size out of range",
						"size=101",
						searchWithInvalidValue("criteria.size.out-of-range", "size",
								"size must be between 1 and 100, but was 101")),
				rejecting(
						"a sort by a field that is not sortable",
						"sort=productId",
						searchWithInvalidValue("criteria.sort.field-unsupported", "sort",
								"sort must be a sortable field, but was productId")));
	}

	@Test
	void filtersAndSortsByTheUnitsThatAreNotReserved() {
		// Given a stock of 20 units with 19 reserved, another of 10 with 4 reserved and another of 5
		store(StockMother.withUnits(E, 20, 19));
		Stock sixAvailable = store(StockMother.withUnits(C, 10, 4));
		Stock fiveAvailable = store(B);

		// When the stocks of at least 5 units are searched, those with more units first
		ResponseSpec response = search("quantity[gte]=5&sort=quantity,desc");

		// Then only the available units count, and are the ones answered
		assertAnswersPage(firstWithAll(DEFAULT_SIZE, sixAvailable, fiveAvailable), response);
	}

	@Test
	void answersAnEmptyPageWhenThereAreNoStocks() {
		// When the stocks are searched
		ResponseSpec response = search("");

		// Then the first page is answered, empty and without pages
		assertAnswersPage(firstWithAll(DEFAULT_SIZE), response);
	}

	@Test
	void answersTwentyStocksByDefault() {
		// Given more stocks than fit in a page of the default size
		List<Stock> stored = IntStream.range(0, DEFAULT_SIZE + 1)
				.mapToObj(index -> store(StockMother.random()))
				.sorted(BY_ID)
				.toList();

		// When the stocks are searched without paging
		ResponseSpec response = search("");

		// Then the first twenty stocks by product id are answered, with the total of stocks
		Stock[] firstTwenty = stored.subList(0, DEFAULT_SIZE).toArray(Stock[]::new);
		assertAnswersPage(withItems(0, DEFAULT_SIZE, stored.size(), firstTwenty), response);
	}

	@Test
	void acceptsTheBracketsOfAFilterWithoutEncoding() {
		// Given the stocks A to F
		STOCKS_A_TO_F.forEach(this::store);

		// When they are filtered with the brackets of the operator sent as they are, as curl -g does
		ResponseSpec response = client.get().uri(URI.create(STOCKS + "?quantity[eq]=5")).exchange();

		// Then the filter is applied
		assertAnswersPage(firstWithAll(DEFAULT_SIZE, B, D), response);
	}

	/** Searches the stocks with the given query string, with its brackets encoded as a client would. */
	private ResponseSpec search(String query) {
		return client.get().uri(query.isEmpty() ? STOCKS : STOCKS + "?" + query).exchange();
	}

	/** Stores the stock as a new one. */
	private Stock store(Stock stock) {
		return stockRepository.save(StockMother.withVersion(stock, null));
	}

	/** A stock with the values that the searches filter and sort by. */
	private static Stock stock(int number, String productName, int quantity, Instant createdAt, Instant updatedAt) {
		return StockMother.withSearchFields(ProductIdMother.numbered(number), ProductNameMother.withValue(productName),
				QuantityMother.of(quantity), CreatedAtMother.at(createdAt), UpdatedAtMother.at(updatedAt));
	}

	private static Arguments rejecting(String scenario, String query, ProblemDetail expected) {
		return arguments(named(scenario, query), expected);
	}

	private static Arguments searching(String scenario, String query, Page<Stock> expected) {
		return arguments(named(scenario, query), expected);
	}

}

package com.vromero.portfolio.catalog_service.product;

import static com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus.AVAILABLE;
import static com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus.DISCONTINUED;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertAnswersPage;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.ProductProblemDetailMother.searchWithInvalidFormat;
import static com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.ProductProblemDetailMother.searchWithInvalidValue;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static com.vromero.portfolio.shared_kernel.utils.mothers.criteria.PageMother.firstWithAll;
import static com.vromero.portfolio.shared_kernel.utils.mothers.criteria.PageMother.withItems;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.Currency;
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

import com.vromero.portfolio.catalog_service.AbstractEndToEndTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.utils.mothers.product.CreatedAtMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Use case: a client searches products, {@code GET /api/v1/products} (ADR-0051).
 * <p>
 * The products are stored directly, in the status and at the moments that the searches need, and the
 * database is emptied before each test, so that a search finds only the products of its test (ADR-0052).
 * <p>
 * Most searches run against the same products, {@link #A} to {@link #F}, designed so that every filter
 * can leave some of them out. Their ids are numbered after their letter, so a search without sorts
 * answers them in that order. Their prices are in several currencies, which searches by amount do not
 * tell apart.
 */
class SearchProductsEndToEndTest extends AbstractEndToEndTest {

	private static final String PRODUCTS = "/api/v1/products";

	private static final int DEFAULT_SIZE = 20;

	private static final Instant ONE_HOUR_AGO = InstantMother.hoursBeforePast(1);

	private static final Instant TWO_HOURS_AGO = InstantMother.hoursBeforePast(2);

	private static final Instant THREE_HOURS_AGO = InstantMother.hoursBeforePast(3);

	// The products A to F: number of the id, name, description, price, status, creation and update moments.
	private static final Product A = product(1, "Running shoes",
			"Light shoes for road and track", "12.50", "EUR", AVAILABLE,
			THREE_HOURS_AGO, THREE_HOURS_AGO);

	private static final Product B = product(2, "Trail running shoes",
			"Grip for mountain trails", "99.90", "EUR", AVAILABLE,
			TWO_HOURS_AGO, ONE_HOUR_AGO);

	private static final Product C = product(3, "Backpack",
			"For a weekend in the mountains", "50.00", "USD", DISCONTINUED,
			ONE_HOUR_AGO, ONE_HOUR_AGO);

	private static final Product D = product(4, "Hiking shoes",
			"Waterproof, for mountain trails", "99.90", "EUR", DISCONTINUED,
			TWO_HOURS_AGO, TWO_HOURS_AGO);

	private static final Product E = product(5, "Backpack",
			"For the city", "5000", "JPY", AVAILABLE,
			ONE_HOUR_AGO, ONE_HOUR_AGO);

	private static final Product F = product(6, "Tent",
			"For two people", "50.00", "EUR", AVAILABLE,
			THREE_HOURS_AGO, TWO_HOURS_AGO);

	private static final List<Product> PRODUCTS_A_TO_F = List.of(A, B, C, D, E, F);

	/** The order in which the database sorts ids: by their bytes, which is the order of their text. */
	private static final Comparator<Product> BY_ID = Comparator.comparing(product -> product.id().value().toString());

	@Autowired
	private ProductRepository productRepository;

	@BeforeEach
	void startWithAnEmptyDatabase() {
		emptyTheDatabase();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void answersThePageOfTheProductsThatMeetTheCriteria(String query, Page<Product> expected) {
		// Given the products A to F
		PRODUCTS_A_TO_F.forEach(this::store);

		// When they are searched with the query string
		ResponseSpec response = search(query);

		// Then the expected page is answered
		assertAnswersPage(expected, response);
	}

	static Stream<Arguments> answersThePageOfTheProductsThatMeetTheCriteria() {
		return Stream.of(
				searching(
						"no criteria: the first page of the default size, by id",
						"",
						firstWithAll(DEFAULT_SIZE, A, B, C, D, E, F)),

				searching(
						"id equal to one",
						"id[eq]=" + B.id(),
						firstWithAll(DEFAULT_SIZE, B)),
				searching(
						"id in a list, repeating the parameter",
						"id[in]=" + E.id() + "&id[in]=" + A.id(),
						firstWithAll(DEFAULT_SIZE, A, E)),

				searching(
						"name equal to one, ignoring case",
						"name[eq]=running SHOES",
						firstWithAll(DEFAULT_SIZE, A)),
				searching(
						"name that contains a text, ignoring case",
						"name[contains]=SHOES",
						firstWithAll(DEFAULT_SIZE, A, B, D)),

				searching(
						"description that contains a text, ignoring case",
						"description[contains]=MOUNTAIN",
						firstWithAll(DEFAULT_SIZE, B, C, D)),
				searching(
						"description that contains several words, in their order",
						"description[contains]=mountain trails",
						firstWithAll(DEFAULT_SIZE, B, D)),

				searching(
						"price equal to an amount, whatever its currency and its decimals",
						"priceAmount[eq]=50",
						firstWithAll(DEFAULT_SIZE, C, F)),
				searching(
						"price greater than an amount",
						"priceAmount[gt]=50.00",
						firstWithAll(DEFAULT_SIZE, B, D, E)),
				searching(
						"price greater than or equal to an amount",
						"priceAmount[gte]=50.00",
						firstWithAll(DEFAULT_SIZE, B, C, D, E, F)),
				searching(
						"price less than an amount",
						"priceAmount[lt]=99.90",
						firstWithAll(DEFAULT_SIZE, A, C, F)),
				searching(
						"price less than or equal to an amount",
						"priceAmount[lte]=99.90",
						firstWithAll(DEFAULT_SIZE, A, B, C, D, F)),
				searching(
						"price between two amounts, separated by a comma",
						"priceAmount[between]=50.00,99.90",
						firstWithAll(DEFAULT_SIZE, B, C, D, F)),

				searching(
						"currency equal to one",
						"priceCurrency[eq]=EUR",
						firstWithAll(DEFAULT_SIZE, A, B, D, F)),
				searching(
						"currency in a list, repeating the parameter",
						"priceCurrency[in]=USD&priceCurrency[in]=JPY",
						firstWithAll(DEFAULT_SIZE, C, E)),

				searching(
						"status equal to one",
						"status[eq]=DISCONTINUED",
						firstWithAll(DEFAULT_SIZE, C, D)),
				searching(
						"status in a list, repeating the parameter",
						"status[in]=AVAILABLE&status[in]=DISCONTINUED",
						firstWithAll(DEFAULT_SIZE, A, B, C, D, E, F)),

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
						"name[contains]=shoes&status[eq]=AVAILABLE",
						firstWithAll(DEFAULT_SIZE, A, B)),
				searching(
						"a text in the name and another in the description",
						"name[contains]=shoes&description[contains]=road",
						firstWithAll(DEFAULT_SIZE, A)),
				searching(
						"a price in a single currency",
						"priceAmount[lte]=50.00&priceCurrency[eq]=EUR",
						firstWithAll(DEFAULT_SIZE, A, F)),
				searching(
						"several filters on the same field, all of them met",
						"priceAmount[gt]=12.50&priceAmount[lt]=99.90",
						firstWithAll(DEFAULT_SIZE, C, F)),
				searching(
						"no product meets the filters",
						"name[eq]=Tent&status[eq]=DISCONTINUED",
						firstWithAll(DEFAULT_SIZE)),

				searching(
						"sorted ascending by default, ties by id",
						"sort=priceAmount",
						firstWithAll(DEFAULT_SIZE, A, C, F, B, D, E)),
				searching(
						"sorted by price, ascending",
						"sort=priceAmount,asc",
						firstWithAll(DEFAULT_SIZE, A, C, F, B, D, E)),
				searching(
						"sorted by price, descending, ties by id",
						"sort=priceAmount,desc",
						firstWithAll(DEFAULT_SIZE, E, B, D, C, F, A)),
				searching(
						"sorted by name",
						"sort=name,asc",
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
						"sort=name,desc&sort=priceAmount,desc",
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
						"name[contains]=shoes&sort=priceAmount,desc",
						firstWithAll(DEFAULT_SIZE, B, D, A)),
				searching(
						"filtered, sorted and paged",
						"status[eq]=AVAILABLE&sort=priceAmount,desc&page=1&size=2",
						withItems(1, 2, 4, F, A)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void rejectsAnInvalidSearchNamingThePartOfTheQueryString(String query, ProblemDetail expected) {
		// When the products are searched with an invalid query string
		ResponseSpec response = search(query);

		// Then it is rejected, naming the parameter as it was sent
		assertAnswers(expected, response);
	}

	static Stream<Arguments> rejectsAnInvalidSearchNamingThePartOfTheQueryString() {
		return Stream.of(
				rejecting(
						"a filter without operator",
						"status=AVAILABLE",
						searchWithInvalidFormat("status")),
				rejecting(
						"an unknown operator",
						"name[like]=shoes",
						searchWithInvalidFormat("name[like]")),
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
						"sort=name,up",
						searchWithInvalidFormat("sort")),

				rejecting(
						"a filter on a field that is not searchable",
						"version[eq]=0",
						searchWithInvalidValue("criteria.filter.field-unknown", "version[eq]",
								"version[eq] must be a searchable field, but was version")),
				rejecting(
						"an operator that the id does not support",
						"id[ne]=1977af23-d1a2-4211-972a-74f7c24323ce",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "id[ne]",
								"id[ne] must be one of [EQ, IN], but was NE")),
				rejecting(
						"an operator that the name does not support",
						"name[in]=Tent",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "name[in]",
								"name[in] must be one of [EQ, CONTAINS], but was IN")),
				rejecting(
						"an operator that the description does not support",
						"description[eq]=Tent",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "description[eq]",
								"description[eq] must be one of [CONTAINS], but was EQ")),
				rejecting(
						"an operator that the amount of the price does not support",
						"priceAmount[ne]=50.00",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "priceAmount[ne]",
								"priceAmount[ne] must be one of [EQ, GT, GTE, LT, LTE, BETWEEN], but was NE")),
				rejecting(
						"an operator that the currency of the price does not support",
						"priceCurrency[ne]=EUR",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "priceCurrency[ne]",
								"priceCurrency[ne] must be one of [EQ, IN], but was NE")),
				rejecting(
						"an operator that the status does not support",
						"status[ne]=AVAILABLE",
						searchWithInvalidValue("criteria.filter.operator-unsupported", "status[ne]",
								"status[ne] must be one of [EQ, IN], but was NE")),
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
						"priceAmount[between]=50.00",
						searchWithInvalidValue("criteria.filter.values-count", "priceAmount[between]",
								"priceAmount[between] must have 2 values, but had 1")),
				rejecting(
						"an id that is not a UUID",
						"id[eq]=not-a-uuid",
						searchWithInvalidValue("value.invalid-uuid", "id[eq]",
								"id[eq] must be a UUID, but was not-a-uuid")),
				rejecting(
						"an id that is not a version 4 UUID",
						"id[eq]=1977af23-d1a2-3211-972a-74f7c24323ce",
						searchWithInvalidValue("value.invalid-uuid", "id[eq]",
								"id[eq] must be a version 4 UUID, but was version 3: "
										+ "1977af23-d1a2-3211-972a-74f7c24323ce")),
				rejecting(
						"a blank name",
						"name[contains]=",
						searchWithInvalidValue("value.blank", "name[contains]",
								"name[contains] must not be blank")),
				rejecting(
						"a blank description",
						"description[contains]=",
						searchWithInvalidValue("value.blank", "description[contains]",
								"description[contains] must not be blank")),
				rejecting(
						"an amount that is not a decimal",
						"priceAmount[lt]=cheap",
						searchWithInvalidValue("value.invalid-decimal", "priceAmount[lt]",
								"priceAmount[lt] must be a decimal in plain notation, such as 12.50, but was cheap")),
				rejecting(
						"a currency that does not exist",
						"priceCurrency[eq]=euro",
						searchWithInvalidValue("value.invalid-currency", "priceCurrency[eq]",
								"priceCurrency[eq] must be an ISO 4217 currency code, such as EUR, but was euro")),
				rejecting(
						"a status that does not exist",
						"status[eq]=available",
						searchWithInvalidValue("value.unknown", "status[eq]",
								"status[eq] must be one of [AVAILABLE, DISCONTINUED], but was available")),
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
						"sort=status",
						searchWithInvalidValue("criteria.sort.field-unsupported", "sort",
								"sort must be a sortable field, but was status")));
	}

	@Test
	void answersAnEmptyPageWhenThereAreNoProducts() {
		// When the products are searched
		ResponseSpec response = search("");

		// Then the first page is answered, empty and without pages
		assertAnswersPage(firstWithAll(DEFAULT_SIZE), response);
	}

	@Test
	void answersTwentyProductsByDefault() {
		// Given more products than fit in a page of the default size
		List<Product> stored = IntStream.range(0, DEFAULT_SIZE + 1)
				.mapToObj(index -> store(ProductMother.random()))
				.sorted(BY_ID)
				.toList();

		// When the products are searched without paging
		ResponseSpec response = search("");

		// Then the first twenty products by id are answered, with the total of products
		Product[] firstTwenty = stored.subList(0, DEFAULT_SIZE).toArray(Product[]::new);
		assertAnswersPage(withItems(0, DEFAULT_SIZE, stored.size(), firstTwenty), response);
	}

	@Test
	void acceptsTheBracketsOfAFilterWithoutEncoding() {
		// Given the products A to F
		PRODUCTS_A_TO_F.forEach(this::store);

		// When they are filtered with the brackets of the operator sent as they are, as curl -g does
		ResponseSpec response = client.get().uri(URI.create(PRODUCTS + "?status[eq]=DISCONTINUED")).exchange();

		// Then the filter is applied
		assertAnswersPage(firstWithAll(DEFAULT_SIZE, C, D), response);
	}

	/** Searches the products with the given query string, with its brackets encoded as a client would. */
	private ResponseSpec search(String query) {
		return client.get().uri(query.isEmpty() ? PRODUCTS : PRODUCTS + "?" + query).exchange();
	}

	/** Stores the product as a new one. */
	private Product store(Product product) {
		return productRepository.save(ProductMother.withVersion(product, null));
	}

	/** A product with the values that the searches filter and sort by. */
	private static Product product(int number, String name, String description, String amount, String currency,
			ProductStatus status, Instant createdAt, Instant updatedAt) {
		return ProductMother.withSearchFields(ProductIdMother.numbered(number), ProductNameMother.withValue(name),
				DescriptionMother.withValue(description), PriceMother.of(amount, Currency.getInstance(currency)),
				status, CreatedAtMother.at(createdAt), UpdatedAtMother.at(updatedAt));
	}

	private static Arguments rejecting(String scenario, String query, ProblemDetail expected) {
		return arguments(named(scenario, query), expected);
	}

	private static Arguments searching(String scenario, String query, Page<Product> expected) {
		return arguments(named(scenario, query), expected);
	}

}

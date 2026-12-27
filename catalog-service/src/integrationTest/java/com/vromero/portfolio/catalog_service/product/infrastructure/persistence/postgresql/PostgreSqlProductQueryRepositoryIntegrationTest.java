package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.catalog_service.AbstractIntegrationTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.utils.mothers.product.CreatedAtMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.UpdatedAtMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.search.ProductFilterMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.search.ProductSortMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.search.ProductValidatedCriteriaMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class PostgreSqlProductQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@Autowired
	private ProductRepository productRepository;

	@BeforeEach
	void startWithAnEmptyDatabase() {
		emptyTheDatabase();
	}

	@Test
	void findsAStoredProduct() {
		// Given a stored product, among others
		Product saved = store(ProductMother.random());
		store(ProductMother.random());

		// When it is searched by its id
		Optional<Product> found = productQueryRepository.findById(saved.id());

		// Then it is found as it was stored, with its version
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsADiscontinuedProduct() {
		// Given a stored product that is discontinued
		Product saved = store(ProductMother.discontinued());

		// When it is searched by its id
		Optional<Product> found = productQueryRepository.findById(saved.id());

		// Then it is found too
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsNothingForAnIdThatIsNotStored() {
		// When a product that is not stored is searched
		Optional<Product> found = productQueryRepository.findById(ProductIdMother.random());

		// Then nothing is found
		assertThat(found).isEmpty();
	}

	@Test
	void searchesTheProductsAsTheyWereStored() {
		// Given an available product and a discontinued one, both stored
		Product available = store(ProductMother.random());
		Product discontinued = store(ProductMother.discontinued());

		// When they are searched without filters
		Page<Product> page = search();

		// Then both are found, as they were stored
		assertThat(page.totalItems()).isEqualTo(2);
		assertThat(page.items()).extracting(Product::id)
				.containsExactlyInAnyOrder(available.id(), discontinued.id());
		assertSameState(available, itemWithId(available.id(), page));
		assertSameState(discontinued, itemWithId(discontinued.id(), page));
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, 1, 1",
			"NE, 1, 2;3",
			"IN, 1;2, 1;2",
			"NIN, 1;2, 3" })
	void filtersById(FilterOperator operator, String ids, String expected) {
		// Given three stored products
		for (int number = 1; number <= 3; number++) {
			store(ProductMother.withId(ProductMother.random(), ProductIdMother.numbered(number)));
		}

		// When they are filtered by id
		Page<Product> page = search(ProductFilterMother.byIds(operator, ids(ids)));

		// Then only the expected products are found
		assertThat(page.items()).extracting(Product::id).containsExactlyInAnyOrderElementsOf(ids(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, running shoes, Running shoes",
			"NE, running shoes, Hiking shoes;Backpack",
			"CONTAINS, SHOES, Running shoes;Hiking shoes",
			"IN, BACKPACK;hiking shoes, Backpack;Hiking shoes",
			"NIN, BACKPACK;hiking shoes, Running shoes" })
	void filtersByNameIgnoringCase(FilterOperator operator, String texts, String expected) {
		// Given stored products with different names
		for (String name : List.of("Running shoes", "Hiking shoes", "Backpack")) {
			storeWithName(name);
		}

		// When they are filtered by name, in another case
		Page<Product> page = search(ProductFilterMother.byNames(operator, split(texts)));

		// Then only the products with the expected names are found
		assertThat(page.items()).extracting(product -> product.name().value())
				.containsExactlyInAnyOrderElementsOf(split(expected));
	}

	@Test
	void filtersByAPartOfTheDescriptionIgnoringCase() {
		// Given stored products with different descriptions
		Product trail = storeWithDescription("Grip for mountain trails");
		storeWithDescription("For road and track");

		// When they are filtered by a text in the middle of a description, in another case
		Page<Product> page = search(ProductFilterMother.byDescription(FilterOperator.CONTAINS, "MOUNTAIN"));

		// Then only the product whose description contains it is found
		assertThat(page.items()).extracting(Product::id).containsExactly(trail.id());
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, 10, 10.00",
			"NE, 10.00, 9.50;100.00",
			"GT, 10, 100.00",
			"GTE, 10, 10.00;100.00",
			"LT, 10, 9.50",
			"LTE, 10, 9.50;10.00",
			"IN, 9.5;100, 9.50;100.00",
			"NIN, 9.5;100, 10.00",
			"BETWEEN, 9.50;10, 9.50;10.00",
			"LT, 9.505, 9.50" })
	void filtersByPriceAmount(FilterOperator operator, String amounts, String expected) {
		// Given stored products of 9.50, 10.00 and 100.00 euros
		storeWithPrice("9.50", MoneyMother.euro());
		storeWithPrice("10.00", MoneyMother.euro());
		storeWithPrice("100.00", MoneyMother.euro());

		// When they are filtered by the amount of their price, with any number of decimals
		Page<Product> page = search(ProductFilterMother.byPriceAmounts(operator, split(amounts)));

		// Then only the products with the expected amounts are found, compared as numbers
		assertThat(page.items()).extracting(product -> product.price().amount().toPlainString())
				.containsExactlyInAnyOrderElementsOf(split(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, EUR, EUR",
			"NE, EUR, JPY",
			"IN, EUR;JPY, EUR;JPY",
			"NIN, EUR, JPY" })
	void filtersByPriceCurrency(FilterOperator operator, String currencies, String expected) {
		// Given stored products with prices in euros and in yens
		storeWithPrice("10", MoneyMother.euro());
		storeWithPrice("10", MoneyMother.yen());

		// When they are filtered by the currency of their price
		Page<Product> page = search(ProductFilterMother.byPriceCurrencies(operator, split(currencies)));

		// Then only the products in the expected currencies are found
		assertThat(page.items()).extracting(product -> product.price().currency().getCurrencyCode())
				.containsExactlyInAnyOrderElementsOf(split(expected));
	}

	@Test
	void sortsByPriceAmountAsANumber() {
		// Given stored products of 100.00, 9.50 and 10.00 euros
		Product hundred = storeWithPrice("100.00", MoneyMother.euro());
		Product nineAndAHalf = storeWithPrice("9.50", MoneyMother.euro());
		Product ten = storeWithPrice("10.00", MoneyMother.euro());

		// When they are searched, the cheapest first
		Page<Product> page = productQueryRepository
				.search(ProductValidatedCriteriaMother.sortedBy(ProductSortMother.cheapestFirst(), 0, 10));

		// Then they are sorted as numbers, not as text
		assertThat(page.items()).extracting(Product::id)
				.containsExactly(nineAndAHalf.id(), ten.id(), hundred.id());
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, AVAILABLE, AVAILABLE",
			"NE, AVAILABLE, DISCONTINUED",
			"IN, AVAILABLE;DISCONTINUED, AVAILABLE;DISCONTINUED",
			"NIN, DISCONTINUED, AVAILABLE" })
	void filtersByStatus(FilterOperator operator, String statuses, String expected) {
		// Given a stored product in each status
		for (ProductStatus status : ProductStatus.values()) {
			store(ProductMother.withStatus(ProductMother.random(), status));
		}

		// When they are filtered by status
		Page<Product> page = search(ProductFilterMother.byStatuses(operator, statuses(statuses)));

		// Then only the products in the expected statuses are found
		assertThat(page.items()).extracting(Product::status)
				.containsExactlyInAnyOrderElementsOf(statuses(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"GT, 2, 1",
			"GTE, 2, 2;1",
			"LT, 2, 3",
			"LTE, 2, 3;2",
			"BETWEEN, 3;2, 3;2" })
	void filtersByCreationMoment(FilterOperator operator, String hoursAgo, String expectedHoursAgo) {
		// Given stored products created one, two and three hours ago
		for (int hours = 1; hours <= 3; hours++) {
			store(createdHoursAgo(hours));
		}

		// When they are filtered by their creation moment
		Page<Product> page = search(ProductFilterMother.byCreationMoments(operator, moments(hoursAgo)));

		// Then only the products created in the range are found
		assertThat(page.items()).extracting(product -> product.createdAt().value())
				.containsExactlyInAnyOrderElementsOf(moments(expectedHoursAgo));
	}

	@ParameterizedTest
	@CsvSource({
			"GT, 2, 1",
			"GTE, 2, 2;1",
			"LT, 2, 3",
			"LTE, 2, 3;2",
			"BETWEEN, 3;2, 3;2" })
	void filtersByUpdateMoment(FilterOperator operator, String hoursAgo, String expectedHoursAgo) {
		// Given stored products created four hours ago and updated one, two and three hours ago
		for (int hours = 1; hours <= 3; hours++) {
			store(ProductMother.withUpdatedAt(createdHoursAgo(4),
					UpdatedAtMother.at(InstantMother.hoursBeforePast(hours))));
		}

		// When they are filtered by their update moment
		Page<Product> page = search(ProductFilterMother.byUpdateMoments(operator, moments(hoursAgo)));

		// Then only the products updated in the range are found
		assertThat(page.items()).extracting(product -> product.updatedAt().value())
				.containsExactlyInAnyOrderElementsOf(moments(expectedHoursAgo));
	}

	@Test
	void findsOnlyTheProductsThatMeetEveryFilter() {
		// Given two stored products with the same name, one of them discontinued, and another available one
		Product expected = storeWithName("Running shoes");
		store(ProductMother.withName(ProductMother.discontinued(), ProductNameMother.withValue("Running shoes")));
		storeWithName("Backpack");

		// When they are filtered by name and status
		Page<Product> page = search(ProductFilterMother.byNames(FilterOperator.CONTAINS, List.of("shoes")),
				ProductFilterMother.byStatuses(FilterOperator.EQ, List.of(ProductStatus.AVAILABLE)));

		// Then only the one that meets both is found, and counted
		assertThat(page.items()).extracting(Product::id).containsExactly(expected.id());
		assertThat(page.totalItems()).isEqualTo(1);
	}

	@Test
	void sortsAndReturnsThePageWithTheTotal() {
		// Given stored products, not in alphabetical order
		Product running = storeWithName("Running shoes");
		Product backpack = storeWithName("Backpack");
		Product hiking = storeWithName("Hiking shoes");

		// When they are searched by name, two per page
		Page<Product> first = searchByName(0, 2);
		Page<Product> second = searchByName(1, 2);

		// Then each page has its products in order, and both have the total
		assertThat(first.items()).extracting(Product::id).containsExactly(backpack.id(), hiking.id());
		assertThat(second.items()).extracting(Product::id).containsExactly(running.id());
		assertThat(first.totalItems()).isEqualTo(3);
		assertThat(second.totalItems()).isEqualTo(3);
	}

	@Test
	void neitherRepeatsNorSkipsProductsWithTheSameSortValue() {
		// Given stored products with the same name
		Product first = storeWithName("Backpack");
		Product second = storeWithName("Backpack");
		Product third = storeWithName("Backpack");

		// When they are searched one per page
		List<ProductId> found = new ArrayList<>();
		for (int page = 0; page < 3; page++) {
			found.addAll(searchByName(page, 1).items().stream().map(Product::id).toList());
		}

		// Then every product is found once, since the id breaks the tie
		assertThat(found).containsExactlyInAnyOrder(first.id(), second.id(), third.id());
	}

	private Page<Product> search(Filter... filters) {
		return productQueryRepository.search(ProductValidatedCriteriaMother.withFilters(filters));
	}

	private Page<Product> searchByName(int page, int size) {
		return productQueryRepository
				.search(ProductValidatedCriteriaMother.sortedBy(ProductSortMother.byName(), page, size));
	}

	/** Stores the product as a new one. */
	private Product store(Product product) {
		return productRepository.save(ProductMother.withVersion(product, null));
	}

	private Product storeWithName(String name) {
		return store(ProductMother.withName(ProductMother.random(), ProductNameMother.withValue(name)));
	}

	private Product storeWithDescription(String description) {
		return store(ProductMother.withDescription(ProductMother.random(), DescriptionMother.withValue(description)));
	}

	private Product storeWithPrice(String amount, Currency currency) {
		return store(ProductMother.withPrice(ProductMother.random(), PriceMother.of(amount, currency)));
	}

	private static Product createdHoursAgo(int hours) {
		return ProductMother.withCreatedAt(ProductMother.random(),
				CreatedAtMother.at(InstantMother.hoursBeforePast(hours)));
	}

	private static Product itemWithId(ProductId id, Page<Product> page) {
		return page.items().stream().filter(product -> product.id().equals(id)).findFirst().orElseThrow();
	}

	private static List<ProductId> ids(String numbers) {
		return numbers(numbers).stream().map(number -> ProductIdMother.numbered(number)).toList();
	}

	private static List<ProductStatus> statuses(String names) {
		return split(names).stream().map(ProductStatus::valueOf).toList();
	}

	private static List<Instant> moments(String hoursAgo) {
		return numbers(hoursAgo).stream().map(hours -> InstantMother.hoursBeforePast(hours)).toList();
	}

	private static List<Integer> numbers(String values) {
		return split(values).stream().map(Integer::valueOf).toList();
	}

	/** The values of a parameter of the test, separated by semicolons. */
	private static List<String> split(String values) {
		return Arrays.asList(values.split(";"));
	}

}

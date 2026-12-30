package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockFilterMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockSortMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockValidatedCriteriaMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class PostgreSqlStockQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void startWithAnEmptyDatabase() {
		emptyTheDatabase();
	}

	@Test
	void findsAStoredStock() {
		// Given a stored stock
		Stock saved = store(StockMother.random());

		// When it is searched by the id of its product
		Optional<Stock> found = stockQueryRepository.findById(saved.id());

		// Then it is found as it was stored, with its version
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsNothingForAProductWithoutStock() {
		// Given a product without a stored stock
		// When its stock is searched
		Optional<Stock> found = stockQueryRepository.findById(ProductIdMother.random());

		// Then nothing is found
		assertThat(found).isEmpty();
	}

	@Test
	void findsTheStocksToUpdateSortedByProductAndLeavesOutTheMissingOnes() {
		// Given stored stocks of the products 1, 2 and 3, and none of the product 4
		Stock second = store(StockMother.withId(StockMother.random(), product(2)));
		Stock first = store(StockMother.withId(StockMother.random(), product(1)));
		store(StockMother.withId(StockMother.random(), product(3)));

		// When those of the products 4, 2 and 1 are searched to update them
		List<Stock> found = inTransaction(
				() -> stockQueryRepository.findByIdsForUpdate(Set.of(product(4), product(2), product(1))));

		// Then the stored ones are found as they were stored, sorted by product
		assertThat(found).extracting(Stock::id).containsExactly(first.id(), second.id());
		assertSameState(first, found.getFirst());
		assertSameState(second, found.getLast());
	}

	@Test
	void locksOnlyTheStocksFoundToUpdate() {
		// Given two stored stocks
		Stock locked = store(StockMother.random());
		Stock free = store(StockMother.random());

		inTransaction(() -> {
			// When one of them is found to update it, in a transaction that has not ended
			stockQueryRepository.findByIdsForUpdate(Set.of(locked.id()));

			// Then another transaction cannot lock it, but it can lock the other one
			assertThat(canBeLockedByAnotherTransaction(locked)).isFalse();
			assertThat(canBeLockedByAnotherTransaction(free)).isTrue();
			return null;
		});

		// And it can lock it once the transaction ends
		assertThat(canBeLockedByAnotherTransaction(locked)).isTrue();
	}

	@Test
	void rejectsFindingStocksToUpdateWithoutATransaction() {
		// Given a stored stock
		Stock stock = store(StockMother.random());

		// When it is searched to update it without a transaction
		// Then it is rejected, since it would not stay locked
		assertThatThrownBy(() -> stockQueryRepository.findByIdsForUpdate(Set.of(stock.id())))
				.isInstanceOf(IllegalTransactionStateException.class);
	}

	@Test
	void searchesTheStocksAsTheyWereStored() {
		// Given two stored stocks
		Stock first = store(StockMother.random());
		Stock second = store(StockMother.random());

		// When they are searched without filters
		Page<Stock> page = search();

		// Then both are found, as they were stored
		assertThat(page.totalItems()).isEqualTo(2);
		assertThat(page.items()).extracting(Stock::id).containsExactlyInAnyOrder(first.id(), second.id());
		Stock found = page.items().stream().filter(stock -> stock.id().equals(first.id())).findFirst().orElseThrow();
		assertSameState(first, found);
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, 1, 1",
			"NE, 1, 2;3",
			"IN, 1;2, 1;2",
			"NIN, 1;2, 3" })
	void filtersByProduct(FilterOperator operator, String products, String expected) {
		// Given stored stocks of three products
		for (int product = 1; product <= 3; product++) {
			store(StockMother.withId(StockMother.random(), product(product)));
		}

		// When they are filtered by product
		Page<Stock> page = search(StockFilterMother.byProducts(operator, products(products)));

		// Then only the stocks of the expected products are found
		assertThat(page.items()).extracting(Stock::id).containsExactlyInAnyOrderElementsOf(products(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, running shoes, Running shoes",
			"NE, running shoes, Hiking shoes;Backpack",
			"CONTAINS, SHOES, Running shoes;Hiking shoes",
			"IN, BACKPACK;hiking shoes, Backpack;Hiking shoes",
			"NIN, BACKPACK;hiking shoes, Running shoes" })
	void filtersByProductNameIgnoringCase(FilterOperator operator, String texts, String expected) {
		// Given stored stocks of products with different names
		for (String name : List.of("Running shoes", "Hiking shoes", "Backpack")) {
			store(StockMother.withProductName(StockMother.random(), ProductNameMother.withValue(name)));
		}

		// When they are filtered by product name, in another case
		Page<Stock> page = search(StockFilterMother.byProductNames(operator, split(texts)));

		// Then only the stocks with the expected names are found
		assertThat(page.items()).extracting(stock -> stock.productName().value())
				.containsExactlyInAnyOrderElementsOf(split(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, 2, 2",
			"NE, 2, 1;3",
			"GT, 2, 3",
			"GTE, 2, 2;3",
			"LT, 2, 1",
			"LTE, 2, 1;2",
			"IN, 1;3, 1;3",
			"NIN, 1;3, 2",
			"BETWEEN, 2;3, 2;3" })
	void filtersByQuantity(FilterOperator operator, String units, String expected) {
		// Given stored stocks of one, two and three units
		storeWithUnits(1);
		storeWithUnits(2);
		storeWithUnits(3);

		// When they are filtered by quantity
		Page<Stock> page = search(StockFilterMother.byQuantities(operator, numbers(units)));

		// Then only the stocks with the expected quantities are found
		assertThat(page.items()).extracting(stock -> stock.quantity().value())
				.containsExactlyInAnyOrderElementsOf(numbers(expected));
	}

	@Test
	void filtersByTheAvailableUnits() {
		// Given a stock of 10 units with 8 reserved, and another one of 5 without reservations
		store(StockMother.withUnits(StockMother.random(), 10, 8));
		Stock withMoreAvailable = storeWithUnits(5);

		// When those with more than 2 units are searched
		Page<Stock> page = search(StockFilterMother.byQuantities(FilterOperator.GT, List.of(2)));

		// Then only the one with 5 available is found
		assertThat(page.items()).containsExactly(withMoreAvailable);
	}

	@ParameterizedTest
	@CsvSource({
			"GT, 2, 1",
			"GTE, 2, 2;1",
			"LT, 2, 3",
			"LTE, 2, 3;2",
			"BETWEEN, 3;2, 3;2" })
	void filtersByCreationMoment(FilterOperator operator, String hoursAgo, String expectedHoursAgo) {
		// Given stored stocks created one, two and three hours ago
		for (int hours = 1; hours <= 3; hours++) {
			store(createdHoursAgo(hours));
		}

		// When they are filtered by their creation moment
		Page<Stock> page = search(StockFilterMother.byCreationMoments(operator, moments(hoursAgo)));

		// Then only the stocks created in the range are found
		assertThat(page.items()).extracting(stock -> stock.createdAt().value())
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
		// Given stored stocks created four hours ago and updated one, two and three hours ago
		for (int hours = 1; hours <= 3; hours++) {
			store(StockMother.withUpdatedAt(createdHoursAgo(4),
					UpdatedAtMother.at(InstantMother.hoursBeforePast(hours))));
		}

		// When they are filtered by their update moment
		Page<Stock> page = search(StockFilterMother.byUpdateMoments(operator, moments(hoursAgo)));

		// Then only the stocks updated in the range are found
		assertThat(page.items()).extracting(stock -> stock.updatedAt().value())
				.containsExactlyInAnyOrderElementsOf(moments(expectedHoursAgo));
	}

	@Test
	void sortsAndReturnsThePageWithTheTotal() {
		// Given stored stocks of 3, 1 and 2 units
		Stock three = storeWithUnits(3);
		Stock one = storeWithUnits(1);
		Stock two = storeWithUnits(2);

		// When they are searched by their units, two per page
		Page<Stock> first = searchFewestUnitsFirst(0, 2);
		Page<Stock> second = searchFewestUnitsFirst(1, 2);

		// Then each page has its stocks in order, and both have the total
		assertThat(first.items()).extracting(Stock::id).containsExactly(one.id(), two.id());
		assertThat(second.items()).extracting(Stock::id).containsExactly(three.id());
		assertThat(first.totalItems()).isEqualTo(3);
		assertThat(second.totalItems()).isEqualTo(3);
	}

	@Test
	void neitherRepeatsNorSkipsStocksWithTheSameSortValue() {
		// Given stored stocks with the same units
		Stock first = storeWithUnits(1);
		Stock second = storeWithUnits(1);
		Stock third = storeWithUnits(1);

		// When they are searched one per page
		List<ProductId> found = new ArrayList<>();
		for (int page = 0; page < 3; page++) {
			found.addAll(searchFewestUnitsFirst(page, 1).items().stream().map(Stock::id).toList());
		}

		// Then every stock is found once, since the id breaks the tie
		assertThat(found).containsExactlyInAnyOrder(first.id(), second.id(), third.id());
	}

	private Page<Stock> search(Filter... filters) {
		return stockQueryRepository.search(StockValidatedCriteriaMother.withFilters(filters));
	}

	private Page<Stock> searchFewestUnitsFirst(int page, int size) {
		return stockQueryRepository
				.search(StockValidatedCriteriaMother.sortedBy(StockSortMother.fewestUnitsFirst(), page, size));
	}

	private <T> T inTransaction(Supplier<T> action) {
		return new TransactionTemplate(transactionManager).execute(status -> action.get());
	}

	/** Tries to lock the row of the stock in a transaction of its own, without waiting. */
	private boolean canBeLockedByAnotherTransaction(Stock stock) {
		TransactionTemplate another = new TransactionTemplate(transactionManager);
		another.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		List<UUID> locked = another.execute(status -> jdbcTemplate.queryForList(
				"SELECT product_id FROM stocks WHERE product_id = ? FOR UPDATE SKIP LOCKED", UUID.class,
				stock.id().value()));
		return !locked.isEmpty();
	}

	/** Stores the stock as a new one. */
	private Stock store(Stock stock) {
		return stockRepository.save(StockMother.withVersion(stock, null));
	}

	private Stock storeWithUnits(int units) {
		return store(StockMother.withQuantity(StockMother.random(), QuantityMother.of(units)));
	}

	private static Stock createdHoursAgo(int hours) {
		return StockMother.withCreatedAt(StockMother.random(),
				CreatedAtMother.at(InstantMother.hoursBeforePast(hours)));
	}

	/** The product with the given number, always the same one. */
	private static ProductId product(int number) {
		return ProductIdMother.withValue(IdMother.numberedValue(number));
	}

	private static List<ProductId> products(String numbers) {
		return numbers(numbers).stream().map(number -> product(number)).toList();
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

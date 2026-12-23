package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockMovementFilterMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockMovementSortMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockMovementValidatedCriteriaMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * The database is shared by every test, and movements are only searched within a product, so each test
 * searches those of the stock of a new product.
 */
class PostgreSqlStockMovementQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private StockMovementQueryRepository stockMovementQueryRepository;

	@Autowired
	private StockMovementRepository stockMovementRepository;

	@Autowired
	private StockRepository stockRepository;

	private Stock stock;

	@BeforeEach
	void storeAStock() {
		stock = storeStock();
	}

	@Test
	void findsAStoredMovement() {
		// Given a stored movement
		StockMovement movement = store(StockMovementMother.of(stock, QuantityChangeMother.random()));

		// When it is searched by its id
		Optional<StockMovement> found = stockMovementQueryRepository.findById(stock.id(), movement.id());

		// Then it is found as it was stored
		assertThat(found).isPresent();
		assertSameState(movement, found.get());
	}

	@Test
	void findsNothingForAMovementThatIsNotStored() {
		// Given a movement id that is not stored
		// When it is searched
		Optional<StockMovement> found = stockMovementQueryRepository.findById(stock.id(),
				StockMovementIdMother.random());

		// Then nothing is found
		assertThat(found).isEmpty();
	}

	@Test
	void findsTheMovementOfTheProductAmongThoseWithTheSameId() {
		// Given two stored movements of different products with the same id
		StockMovement movement = store(StockMovementMother.of(stock, QuantityChangeMother.entryOf(5)));
		store(StockMovementMother.withId(StockMovementMother.of(storeStock(), QuantityChangeMother.entryOf(3)),
				movement.id()));

		// When the one of the first product is searched
		Optional<StockMovement> found = stockMovementQueryRepository.findById(stock.id(), movement.id());

		// Then it is the one found
		assertThat(found).isPresent();
		assertSameState(movement, found.get());
	}

	@Test
	void findsTheMovementsOfSeveralProductsWithTheSameId() {
		// Given stored movements of three products with the same id, and another one of the first product
		StockMovement first = store(StockMovementMother.of(stock, QuantityChangeMother.exitOf(1)));
		StockMovement second = storeWithTheIdOf(first, storeStock());
		storeWithTheIdOf(first, storeStock());
		store(StockMovementMother.of(stock, QuantityChangeMother.random()));
		Stock withoutMovement = storeStock();

		// When those of the first two products and of one without movements are searched by that id
		List<StockMovement> found = stockMovementQueryRepository
				.findByIds(Set.of(first.productId(), second.productId(), withoutMovement.id()), first.id());

		// Then only the movements of the first two products with that id are found
		assertThat(found).containsExactlyInAnyOrder(first, second);
	}

	@Test
	void searchesTheMovementsOfAProductAsTheyWereStored() {
		// Given two stored movements of a product and one of another product
		StockMovement first = store(StockMovementMother.of(stock, QuantityChangeMother.random()));
		StockMovement second = store(StockMovementMother.of(stock, QuantityChangeMother.random()));
		store(StockMovementMother.of(storeStock(), QuantityChangeMother.random()));

		// When the movements of the product are searched, without filters
		Page<StockMovement> page = search();

		// Then only the movements of the product are found, as they were stored
		assertThat(page.totalItems()).isEqualTo(2);
		assertThat(page.items()).extracting(StockMovement::id).containsExactlyInAnyOrder(first.id(), second.id());
		StockMovement found = page.items().stream().filter(movement -> movement.id().equals(first.id())).findFirst()
				.orElseThrow();
		assertSameState(first, found);
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, 5, 5",
			"NE, 5, -2;3",
			"GT, 3, 5",
			"GTE, 3, 3;5",
			"LT, 0, -2",
			"LTE, 3, -2;3",
			"IN, -2;5, -2;5",
			"NIN, -2;5, 3",
			"BETWEEN, -2;3, -2;3" })
	void filtersByChange(FilterOperator operator, String units, String expected) {
		// Given stored movements of a product of 2 units that leave, and 3 and 5 that enter
		for (int change : List.of(-2, 3, 5)) {
			store(StockMovementMother.of(stock, QuantityChange.of(change)));
		}

		// When they are filtered by change
		Page<StockMovement> page = search(StockMovementFilterMother.byChanges(operator, numbers(units)));

		// Then only the movements of the expected units are found
		assertThat(page.items()).extracting(movement -> movement.change().value())
				.containsExactlyInAnyOrderElementsOf(numbers(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"GT, 2, 1",
			"GTE, 2, 2;1",
			"LT, 2, 3",
			"LTE, 2, 3;2",
			"BETWEEN, 3;2, 3;2" })
	void filtersByCreationMoment(FilterOperator operator, String hoursAgo, String expectedHoursAgo) {
		// Given stored movements of a product created one, two and three hours ago
		storeCreatedHoursAgo(1);
		storeCreatedHoursAgo(2);
		storeCreatedHoursAgo(3);

		// When they are filtered by their creation moment
		Page<StockMovement> page = search(StockMovementFilterMother.byCreationMoments(operator, moments(hoursAgo)));

		// Then only the movements created in the range are found
		assertThat(page.items()).extracting(movement -> movement.createdAt().value())
				.containsExactlyInAnyOrderElementsOf(moments(expectedHoursAgo));
	}

	@Test
	void filtersOnlyTheMovementsOfTheProduct() {
		// Given a stored movement of a product, and another of the same units of another product
		StockMovement movement = store(StockMovementMother.of(stock, QuantityChangeMother.entryOf(5)));
		store(StockMovementMother.of(storeStock(), QuantityChangeMother.entryOf(5)));

		// When the movements of the product are filtered by those units
		Page<StockMovement> page = search(StockMovementFilterMother.byChanges(FilterOperator.EQ, List.of(5)));

		// Then only the one of the product is found and counted
		assertThat(page.items()).extracting(StockMovement::id).containsExactly(movement.id());
		assertThat(page.totalItems()).isEqualTo(1);
	}

	@Test
	void sortsNewestFirstAndReturnsThePageWithTheTotal() {
		// Given stored movements of a product created one, two and three hours ago
		StockMovement newest = storeCreatedHoursAgo(1);
		StockMovement middle = storeCreatedHoursAgo(2);
		StockMovement oldest = storeCreatedHoursAgo(3);

		// When they are searched newest first, two per page
		Page<StockMovement> first = searchNewestFirst(0, 2);
		Page<StockMovement> second = searchNewestFirst(1, 2);

		// Then each page has its movements in order, and both have the total
		assertThat(first.items()).extracting(StockMovement::id).containsExactly(newest.id(), middle.id());
		assertThat(second.items()).extracting(StockMovement::id).containsExactly(oldest.id());
		assertThat(first.totalItems()).isEqualTo(3);
		assertThat(second.totalItems()).isEqualTo(3);
	}

	@Test
	void neitherRepeatsNorSkipsMovementsWithTheSameSortValue() {
		// Given stored movements of a product created at the same moment
		StockMovement first = storeCreatedHoursAgo(1);
		StockMovement second = storeCreatedHoursAgo(1);
		StockMovement third = storeCreatedHoursAgo(1);

		// When they are searched one per page
		List<StockMovementId> found = new ArrayList<>();
		for (int page = 0; page < 3; page++) {
			found.addAll(searchNewestFirst(page, 1).items().stream().map(StockMovement::id).toList());
		}

		// Then every movement is found once, since the id breaks the tie
		assertThat(found).containsExactlyInAnyOrder(first.id(), second.id(), third.id());
	}

	/** Searches the movements of the product of the test. */
	private Page<StockMovement> search(Filter... filters) {
		return stockMovementQueryRepository.search(stock.id(),
				StockMovementValidatedCriteriaMother.withFilters(filters));
	}

	private Page<StockMovement> searchNewestFirst(int page, int size) {
		return stockMovementQueryRepository.search(stock.id(),
				StockMovementValidatedCriteriaMother.sortedBy(StockMovementSortMother.newestFirst(), page, size));
	}

	private Stock storeStock() {
		return stockRepository.save(StockMother.withVersion(StockMother.random(), null));
	}

	private StockMovement store(StockMovement movement) {
		stockMovementRepository.save(movement);
		return movement;
	}

	/** Stores a movement of the stock with the id of the given one, as in an operation on both. */
	private StockMovement storeWithTheIdOf(StockMovement movement, Stock other) {
		return store(StockMovementMother.withId(StockMovementMother.of(other, QuantityChangeMother.random()),
				movement.id()));
	}

	private StockMovement storeCreatedHoursAgo(int hours) {
		return store(StockMovementMother.withCreatedAt(StockMovementMother.of(stock, QuantityChangeMother.random()),
				CreatedAtMother.at(InstantMother.hoursBeforePast(hours))));
	}

	private static List<Instant> moments(String hoursAgo) {
		return numbers(hoursAgo).stream().map(hours -> InstantMother.hoursBeforePast(hours)).toList();
	}

	/** The numbers of a parameter of the test, separated by semicolons. */
	private static List<Integer> numbers(String values) {
		return Arrays.stream(values.split(";")).map(Integer::valueOf).toList();
	}

}

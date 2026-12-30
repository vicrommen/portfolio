package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertCreatedFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class PostgreSqlStockRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockJpaRepository stockJpaRepository;

	@Test
	void savesANewStock() {
		// Given a newly registered stock, without a version
		Stock stock = register();

		// When it is saved
		Stock saved = stockRepository.save(stock);

		// Then it is returned with its first version, and stored as it was
		assertCreatedFrom(0, saved.version());
		assertSameState(StockMother.withVersion(stock, saved.version()), saved);
		assertSameState(saved, stored(stock));
	}

	@Test
	void savesAChangeAndReturnsTheNewVersion() {
		// Given a stored stock
		Stock saved = stockRepository.save(register());

		// When it is adjusted and saved again
		Stock adjusted = stockRepository.save(adjust(saved));

		// Then it is returned with the next version, as it is stored
		assertCreatedFrom(saved.version().value() + 1, adjusted.version());
		assertSameState(adjusted, stored(saved));
	}

	@Test
	void savesSeveralStocksAndReturnsThemInTheSameOrder() {
		// Given a stored stock that has been adjusted, and a new one
		Stock adjusted = adjust(stockRepository.save(register()));
		Stock registered = register();

		// When both are saved
		List<Stock> saved = stockRepository.saveAll(List.of(adjusted, registered));

		// Then each one is returned with its new version, as it is stored
		assertThat(saved).containsExactly(adjusted, registered);
		assertCreatedFrom(adjusted.version().value() + 1, saved.getFirst().version());
		assertCreatedFrom(0, saved.getLast().version());
		assertSameState(saved.getFirst(), stored(adjusted));
		assertSameState(saved.getLast(), stored(registered));
	}

	@Test
	void savesNoneWhenOneWasChangedByAnotherOperation() {
		// Given two stored stocks, one of them already changed by another operation
		Stock first = stockRepository.save(register());
		Stock second = stockRepository.save(register());
		Stock changed = stockRepository.save(adjust(second));

		// When a change of both is saved
		List<Stock> changes = List.of(adjust(first), adjust(second));

		// Then it is rejected as a version conflict, and both are left as they were
		assertThatThrownBy(() -> stockRepository.saveAll(changes)).isInstanceOf(OptimisticLockingFailureException.class);
		assertSameState(first, stored(first));
		assertSameState(changed, stored(second));
	}

	@Test
	void savesTheReservedUnits() {
		// Given a new stock of 10 units, 3 of them reserved
		Stock stock = StockMother.withUnits(register(), 10, 3);

		// When it is saved
		Stock saved = stockRepository.save(stock);

		// Then both quantities are returned and stored as they were
		assertSameState(StockMother.withVersion(stock, saved.version()), saved);
		assertSameState(saved, stored(stock));
	}

	@Test
	void rejectsANewStockOfAProductThatAlreadyHasOne() {
		// Given a new stock that has already been saved
		Stock stock = register();
		stockRepository.save(stock);

		// When it is saved again as a new stock
		// Then it is rejected by the primary key
		assertThatThrownBy(() -> stockRepository.save(stock)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void savesTheStockOfAProductWithoutOne() {
		// Given a newly registered stock, without a version
		Stock stock = register();

		// When it is saved if its product has none
		Stock saved = stockRepository.saveIfAbsent(stock).orElseThrow();

		// Then it is returned with its first version, and stored as it was
		assertCreatedFrom(0, saved.version());
		assertSameState(StockMother.withVersion(stock, saved.version()), saved);
		assertSameState(saved, stored(stock));
	}

	@Test
	void leavesTheStockThatAProductAlreadyHas() {
		// Given a product whose stock has been saved
		Stock first = stockRepository.saveIfAbsent(register()).orElseThrow();

		// When another new stock of the product is saved if it has none
		Optional<Stock> second = stockRepository.saveIfAbsent(StockMother.withId(register(), first.id()));

		// Then nothing is saved, and the first one is left as it was
		assertThat(second).isEmpty();
		assertSameState(first, stored(first));
	}

	@Test
	void rejectsAStockChangedByAnotherOperation() {
		// Given a stored stock, loaded by two operations, that one of them has already changed
		Stock saved = stockRepository.save(register());
		stockRepository.save(adjust(saved));

		// When the other one saves its own change
		Stock outdated = adjust(saved);

		// Then it is rejected as a version conflict
		assertThatThrownBy(() -> stockRepository.save(outdated)).isInstanceOf(OptimisticLockingFailureException.class);
	}

	@Test
	void rejectsAStockThatIsNotStored() {
		// Given a stock with a version that is not stored
		Stock stock = StockMother.withVersion(StockMother.random(), VersionMother.stored());

		// When it is saved
		// Then it is rejected as a version conflict
		assertThatThrownBy(() -> stockRepository.save(stock)).isInstanceOf(OptimisticLockingFailureException.class);
	}

	private static Stock register() {
		return Stock.register(ProductIdMother.random(), ProductNameMother.random(), InstantMother.fixedClock()).value();
	}

	private static Stock adjust(Stock stock) {
		return stock.adjust(StockMovementMother.of(stock, QuantityChangeMother.random())).value();
	}

	private Stock stored(Stock stock) {
		return StockMapper.toDomain(stockJpaRepository.findById(stock.id().value()).orElseThrow());
	}

}

package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class PostgreSqlStockMovementRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private StockMovementRepository stockMovementRepository;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockMovementJpaRepository stockMovementJpaRepository;

	@Test
	void savesAMovement() {
		// Given a movement of a stored stock
		StockMovement movement = StockMovementMother.of(storeStock(), QuantityChangeMother.exitOf(2));

		// When it is saved
		StockMovement saved = stockMovementRepository.save(movement);

		// Then it is returned with its version, and stored as it was
		assertThat(saved.version()).isNotNull();
		assertSameState(StockMovementMother.withVersion(movement, saved.version()), saved);
		assertSameState(saved, stored(movement));
	}

	@Test
	void savesAConfirmedMovementAndReturnsTheNewVersion() {
		// Given a stored pending movement
		StockMovement pending = stockMovementRepository.save(StockMovementMother.pendingExitOf(storeStock(), 1));

		// When it is confirmed and saved again
		StockMovement confirmed = stockMovementRepository.save(pending.confirm(InstantMother.fixedClock()));

		// Then it is returned with the next version, and stored as confirmed
		assertThat(confirmed.version().value()).isEqualTo(pending.version().value() + 1);
		assertThat(confirmed.status()).isEqualTo(StockMovementStatus.CONFIRMED);
		assertSameState(confirmed, stored(pending));
	}

	@Test
	void rejectsAMovementThatWasChangedSinceItWasLoadedAndKeepsTheStoredOne() {
		// Given a pending movement that was confirmed after another operation loaded it
		StockMovement loaded = stockMovementRepository.save(StockMovementMother.pendingExitOf(storeStock(), 1));
		StockMovement confirmed = stockMovementRepository.save(loaded.confirm(InstantMother.fixedClock()));

		// When the other operation cancels it
		// Then it is rejected as a conflict, and it is still confirmed
		StockMovement cancelled = loaded.cancel(InstantMother.fixedClock());
		assertThatThrownBy(() -> stockMovementRepository.save(cancelled))
				.isInstanceOf(OptimisticLockingFailureException.class);
		assertSameState(confirmed, stored(loaded));
	}

	@Test
	void rejectsAMovementWhoseIdIsAlreadyStoredAndKeepsTheStoredOne() {
		// Given a stored movement, and another one of the same product with its id but other units
		StockMovement movement = StockMovementMother.of(storeStock(), QuantityChangeMother.entryOf(5));
		StockMovement saved = stockMovementRepository.save(movement);
		StockMovement sameId = StockMovementMother.withChange(movement, QuantityChangeMother.entryOf(3));

		// When the other one is saved
		// Then it is rejected by the primary key, and the stored one is not overwritten
		assertThatThrownBy(() -> stockMovementRepository.save(sameId))
				.isInstanceOf(DataIntegrityViolationException.class);
		assertSameState(saved, stored(movement));
	}

	@Test
	void savesMovementsOfSeveralProductsWithTheSameId() {
		// Given two movements of different products with the same id
		StockMovement first = StockMovementMother.of(storeStock(), QuantityChangeMother.exitOf(1));
		StockMovement second = StockMovementMother
				.withId(StockMovementMother.of(storeStock(), QuantityChangeMother.exitOf(2)), first.id());

		// When both are saved
		List<StockMovement> saved = stockMovementRepository.saveAll(List.of(first, second));

		// Then each one is returned in the same order, as it is stored
		assertThat(saved).containsExactly(first, second);
		assertSameState(saved.getFirst(), stored(first));
		assertSameState(saved.getLast(), stored(second));
	}

	@Test
	void rejectsAMovementOfAProductWithoutStock() {
		// Given a movement of a product whose stock is not stored
		StockMovement movement = StockMovementMother.random();

		// When it is saved
		// Then it is rejected by the foreign key
		assertThatThrownBy(() -> stockMovementRepository.save(movement))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private Stock storeStock() {
		return stockRepository.save(StockMother.withVersion(StockMother.random(), null));
	}

	private StockMovement stored(StockMovement movement) {
		return StockMovementMapper.toDomain(stockMovementJpaRepository.findById(StockMovementMapper.toEntity(movement).getId()).orElseThrow());
	}

}

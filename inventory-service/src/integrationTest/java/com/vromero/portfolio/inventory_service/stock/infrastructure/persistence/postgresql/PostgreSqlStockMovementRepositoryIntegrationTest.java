package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;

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
		stockMovementRepository.save(movement);

		// Then it is stored as it was
		assertSameState(movement, stored(movement));
	}

	@Test
	void rejectsAMovementWhoseIdIsAlreadyStoredAndKeepsTheStoredOne() {
		// Given a stored movement, and another one of the same product with its id but other units
		StockMovement movement = StockMovementMother.of(storeStock(), QuantityChangeMother.entryOf(5));
		stockMovementRepository.save(movement);
		StockMovement sameId = StockMovementMother.withChange(movement, QuantityChangeMother.entryOf(3));

		// When the other one is saved
		// Then it is rejected by the primary key, and the stored one is not overwritten
		assertThatThrownBy(() -> stockMovementRepository.save(sameId))
				.isInstanceOf(DataIntegrityViolationException.class);
		assertSameState(movement, stored(movement));
	}

	@Test
	void savesMovementsOfSeveralProductsWithTheSameId() {
		// Given two movements of different products with the same id
		StockMovement first = StockMovementMother.of(storeStock(), QuantityChangeMother.exitOf(1));
		StockMovement second = StockMovementMother
				.withId(StockMovementMother.of(storeStock(), QuantityChangeMother.exitOf(2)), first.id());

		// When both are saved
		stockMovementRepository.save(first);
		stockMovementRepository.save(second);

		// Then each one is stored as it was
		assertSameState(first, stored(first));
		assertSameState(second, stored(second));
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

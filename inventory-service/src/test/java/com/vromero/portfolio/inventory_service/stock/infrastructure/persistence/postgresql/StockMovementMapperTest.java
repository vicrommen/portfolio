package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityChangeAssertions.assertRejectedAsZero;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameState;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;

class StockMovementMapperTest {

	@Test
	void rebuildsAMovementWithEveryPart() {
		// Given a movement
		StockMovement movement = StockMovementMother.random();

		// When it is mapped to an entity and back
		StockMovement rebuilt = StockMovementMapper.toDomain(StockMovementMapper.toEntity(movement));

		// Then every part is kept
		assertSameState(movement, rebuilt);
	}

	@Test
	void keepsTheSignOfTheUnitsThatLeave() {
		// Given a movement of units that leave the stock
		StockMovement movement = StockMovementMother.withChange(StockMovementMother.random(),
				QuantityChangeMother.exitOf(2));

		// When it is mapped to an entity and back
		StockMovement rebuilt = StockMovementMapper.toDomain(StockMovementMapper.toEntity(movement));

		// Then the units still leave
		assertSameState(movement, rebuilt);
	}

	@Test
	void rejectsAStoredChangeOfZeroUnits() {
		// Given a stored movement of zero units
		StockMovementEntity stored = StockMovementMapper.toEntity(StockMovementMother.random());
		StockMovementEntity entity = new StockMovementEntity(stored.getId(), stored.getProductId(),
				QuantityChangeMother.zero(), stored.getCreatedAt());

		// When it is rebuilt
		// Then it is rejected because of the change
		assertRejectedAsZero(() -> StockMovementMapper.toDomain(entity));
	}

}

package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityChangeAssertions.assertRejectedAsZero;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameState;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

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
	void keepsTheMomentOfTheLastUpdateApartFromTheCreation() {
		// Given a movement created before its last update
		StockMovement movement = StockMovementMother.withCreatedAt(StockMovementMother.random(),
				CreatedAtMother.random());

		// When it is mapped to an entity and back
		StockMovement rebuilt = StockMovementMapper.toDomain(StockMovementMapper.toEntity(movement));

		// Then both moments are kept
		assertSameState(movement, rebuilt);
	}

	@Test
	void keepsTheVersionOfAStoredMovement() {
		// Given a stored movement
		StockMovement movement = StockMovementMother.withVersion(StockMovementMother.random(),
				VersionMother.stored());

		// When it is mapped to an entity and back
		StockMovement rebuilt = StockMovementMapper.toDomain(StockMovementMapper.toEntity(movement));

		// Then it keeps its version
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

	@ParameterizedTest
	@EnumSource(StockMovementStatus.class)
	void keepsTheStatus(StockMovementStatus status) {
		// Given a movement in a status
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.random(), status);

		// When it is mapped to an entity and back
		StockMovement rebuilt = StockMovementMapper.toDomain(StockMovementMapper.toEntity(movement));

		// Then it is still in that status
		assertSameState(movement, rebuilt);
	}

	@Test
	void rejectsAStoredChangeOfZeroUnits() {
		// Given a stored movement of zero units
		StockMovementEntity stored = StockMovementMapper.toEntity(StockMovementMother.random());
		StockMovementEntity entity = new StockMovementEntity(stored.getId(), QuantityChangeMother.zero(),
				stored.getStatus(), stored.getCreatedAt(), stored.getUpdatedAt(), stored.getVersion());

		// When it is rebuilt
		// Then it is rejected because of the change
		assertRejectedAsZero(() -> StockMovementMapper.toDomain(entity));
	}

}

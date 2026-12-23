package com.vromero.portfolio.inventory_service.stock.domain.movement;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementIdAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementIdMother;

class StockMovementIdTest {

	@Test
	void createsFromUuid() {
		// Given a valid UUID
		UUID value = StockMovementIdMother.validValue();

		// When a StockMovementId is created from it
		StockMovementId movementId = StockMovementId.of(value);

		// Then it holds that value
		assertCreatedFrom(value, movementId);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing StockMovementId
		StockMovementId movementId = StockMovementIdMother.random();

		// When another StockMovementId is created with the same value
		StockMovementId sameValue = StockMovementIdMother.withValue(movementId.value());

		// Then both are equal
		assertEquals(movementId, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a StockMovementId is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> StockMovementId.of((UUID) null));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = StockMovementIdMother.nonVersion4Value();

		// When a StockMovementId is created from it
		// Then it is rejected because of its version
		assertRejectedAsNotVersion4(value, () -> StockMovementId.of(value));
	}

}

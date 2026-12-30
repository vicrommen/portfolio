package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentIdAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;

class AdjustmentIdTest {

	@Test
	void createsFromUuid() {
		// Given a valid UUID
		UUID value = AdjustmentIdMother.validValue();

		// When an AdjustmentId is created from it
		AdjustmentId adjustmentId = AdjustmentId.of(value);

		// Then it holds that value
		assertCreatedFrom(value, adjustmentId);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing AdjustmentId
		AdjustmentId adjustmentId = AdjustmentIdMother.random();

		// When another AdjustmentId is created with the same value
		AdjustmentId sameValue = AdjustmentIdMother.withValue(adjustmentId.value());

		// Then both are equal
		assertEquals(adjustmentId, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When an AdjustmentId is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> AdjustmentId.of((UUID) null));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = AdjustmentIdMother.nonVersion4Value();

		// When an AdjustmentId is created from it
		// Then it is rejected because of its version
		assertRejectedAsNotVersion4(value, () -> AdjustmentId.of(value));
	}

}

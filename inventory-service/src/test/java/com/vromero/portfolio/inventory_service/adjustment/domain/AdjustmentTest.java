package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertAnotherAdjustment;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsWithoutChanges;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertSameAdjustment;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;

class AdjustmentTest {

	@Test
	void holdsItsIdItsStatusAndTheChangeOfEachProduct() {
		// Given an id and the changes of two products
		AdjustmentId id = AdjustmentIdMother.random();
		Map<ProductId, QuantityChange> changes = AdjustmentMother.randomChanges();

		// When a pending adjustment is created from them
		Adjustment adjustment = new Adjustment(id, AdjustmentStatus.PENDING, changes);

		// Then it holds them
		assertCreatedFrom(id, AdjustmentStatus.PENDING, changes, adjustment);
	}

	@Test
	void isTheSameAdjustmentWhenIdsAreEqualWhateverItsState() {
		// Given a confirmed adjustment
		Adjustment adjustment = AdjustmentMother.random();

		// When another one has the same id but another status
		Adjustment otherStatus = AdjustmentMother.withStatus(adjustment, AdjustmentStatus.CANCELLED);

		// Then both are the same adjustment
		assertSameAdjustment(adjustment, otherStatus);
	}

	@Test
	void isAnotherAdjustmentWhenIdsDiffer() {
		// Given an adjustment
		Adjustment adjustment = AdjustmentMother.random();

		// When another one has the same data but a different id
		Adjustment otherId = AdjustmentMother.withId(adjustment, AdjustmentIdMother.random());

		// Then they are different adjustments
		assertAnotherAdjustment(adjustment, otherId);
	}

	@Test
	void rejectsMissingParts() {
		// Given an adjustment
		Adjustment adjustment = AdjustmentMother.random();

		// When one of its parts is missing
		// Then it is rejected, naming the part
		assertRejectedAsMissing("adjustmentId", () -> AdjustmentMother.withId(adjustment, null));
		assertRejectedAsMissing("status", () -> AdjustmentMother.withStatus(adjustment, null));
		assertRejectedAsMissing("changes", () -> AdjustmentMother.withChanges(adjustment, null));
	}

	@Test
	void rejectsAnAdjustmentWithoutChanges() {
		// Given an adjustment
		Adjustment adjustment = AdjustmentMother.random();

		// When it has no changes
		// Then it is rejected
		assertRejectedAsWithoutChanges(() -> AdjustmentMother.withChanges(adjustment, Map.of()));
	}

}

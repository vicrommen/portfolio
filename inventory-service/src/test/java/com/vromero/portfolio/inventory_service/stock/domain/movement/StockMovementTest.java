package com.vromero.portfolio.inventory_service.stock.domain.movement;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertAnotherMovement;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertCreatedAsConfirmed;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameMovement;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class StockMovementTest {

	@Test
	void isCreatedConfirmedAtTheCurrentMomentOfTheClock() {
		// Given an id, a product and a change
		StockMovementId id = StockMovementIdMother.random();
		ProductId productId = ProductIdMother.random();
		QuantityChange change = QuantityChangeMother.random();

		// When a confirmed movement is created from them
		StockMovement movement = StockMovement.confirmed(id, productId, change, InstantMother.fixedClock());

		// Then it holds them, is confirmed and was created now
		assertCreatedAsConfirmed(id, productId, change, InstantMother.now(), movement);
	}

	@Test
	void isTheSameMovementWhenProductAndIdAreEqualWhateverItsData() {
		// Given a movement
		StockMovement movement = StockMovementMother.random();

		// When another one has the same product and id but a different change
		StockMovement otherData = StockMovementMother.withChange(movement, QuantityChangeMother.exitOf(1));

		// Then both are the same movement
		assertSameMovement(movement, otherData);
	}

	@Test
	void isAnotherMovementWhenIdsDiffer() {
		// Given a movement
		StockMovement movement = StockMovementMother.random();

		// When another one has the same data but a different id
		StockMovement otherId = StockMovementMother.withId(movement, StockMovementIdMother.random());

		// Then they are different movements
		assertAnotherMovement(movement, otherId);
	}

	@Test
	void isAnotherMovementWhenProductsDiffer() {
		// Given a movement
		StockMovement movement = StockMovementMother.random();

		// When another one has the same id but a different product, as in an operation on both
		StockMovement otherProduct = StockMovementMother.withProductId(movement, ProductIdMother.random());

		// Then they are different movements
		assertAnotherMovement(movement, otherProduct);
	}

	@Test
	void rejectsMissingId() {
		// When a movement is rebuilt without id
		// Then it is rejected
		assertRejectedAsMissing("movementId", () -> StockMovementMother.withId(StockMovementMother.random(), null));
	}

	@Test
	void rejectsMissingProductId() {
		// When a movement is rebuilt without product id
		// Then it is rejected
		assertRejectedAsMissing("productId",
				() -> StockMovementMother.withProductId(StockMovementMother.random(), null));
	}

	@Test
	void rejectsMissingChange() {
		// When a movement is rebuilt without change
		// Then it is rejected
		assertRejectedAsMissing("change", () -> StockMovementMother.withChange(StockMovementMother.random(), null));
	}

	@Test
	void rejectsMissingStatus() {
		// When a movement is rebuilt without status
		// Then it is rejected
		assertRejectedAsMissing("status", () -> StockMovementMother.withStatus(StockMovementMother.random(), null));
	}

	@Test
	void rejectsMissingCreatedAt() {
		// When a movement is rebuilt without creation moment
		// Then it is rejected
		assertRejectedAsMissing("createdAt",
				() -> StockMovementMother.withCreatedAt(StockMovementMother.random(), null));
	}

}

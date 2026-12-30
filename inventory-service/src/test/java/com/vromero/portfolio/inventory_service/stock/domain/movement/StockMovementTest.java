package com.vromero.portfolio.inventory_service.stock.domain.movement;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertAnotherMovement;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertChangedTo;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertCreatedAsConfirmed;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertCreatedAsPending;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertHasNoVersion;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsNotAnExit;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsNotInStatus;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsOfAnotherProduct;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsUpdatedBeforeCreated;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertSameMovement;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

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
		assertHasNoVersion(movement);
	}

	@Test
	void isCreatedPendingAtTheCurrentMomentOfTheClock() {
		// Given an id, a product and some units that leave
		StockMovementId id = StockMovementIdMother.random();
		ProductId productId = ProductIdMother.random();
		QuantityChange change = QuantityChangeMother.exitOf(2);

		// When a pending movement is created from them
		StockMovement movement = StockMovement.pending(id, productId, change, InstantMother.fixedClock());

		// Then it holds them, is pending and was created now
		assertCreatedAsPending(id, productId, change, InstantMother.now(), movement);
		assertHasNoVersion(movement);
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
	void isAcceptedByTheStockOfItsProduct() {
		// Given a movement
		StockMovement movement = StockMovementMother.random();

		// When it is validated for its product
		// Then it is accepted
		assertThatCode(() -> movement.validateOfProduct(movement.productId())).doesNotThrowAnyException();
	}

	@Test
	void isRejectedByTheStockOfAnotherProduct() {
		// Given a movement and another product
		StockMovement movement = StockMovementMother.random();
		ProductId anotherProduct = ProductIdMother.random();

		// When it is validated for the other product
		// Then it is rejected
		assertRejectedAsOfAnotherProduct(anotherProduct, movement, () -> movement.validateOfProduct(anotherProduct));
	}

	@ParameterizedTest
	@EnumSource(StockMovementStatus.class)
	void isAcceptedInItsStatus(StockMovementStatus status) {
		// Given a movement in a status
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.random(), status);

		// When that status is required
		// Then it is accepted
		assertThatCode(() -> movement.validateStatus(status)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
	void isRejectedInAnotherStatus(StockMovementStatus status) {
		// Given a movement that is not pending
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.random(), status);

		// When it is required to be pending
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement,
				() -> movement.validateStatus(StockMovementStatus.PENDING));
	}

	@Test
	void isAcceptedAsAnExitWhenItsUnitsLeave() {
		// Given a movement of units that leave
		StockMovement movement = StockMovementMother.withChange(StockMovementMother.random(),
				QuantityChangeMother.exitOf(1));

		// When an exit is required
		// Then it is accepted
		assertThatCode(movement::validateIsExit).doesNotThrowAnyException();
	}

	@Test
	void isRejectedAsAnExitWhenItsUnitsEnter() {
		// Given a movement of units that enter
		StockMovement movement = StockMovementMother.withChange(StockMovementMother.random(),
				QuantityChangeMother.entryOf(1));

		// When an exit is required
		// Then it is rejected
		assertRejectedAsNotAnExit(movement, movement::validateIsExit);
	}

	@Test
	void isAcceptedAsAPendingExitOfItsProduct() {
		// Given a pending movement of units that leave
		StockMovement movement = pending(QuantityChangeMother.exitOf(1));

		// When a pending exit of its product is required
		// Then it is accepted
		assertThatCode(() -> movement.validatePendingExitOf(movement.productId())).doesNotThrowAnyException();
	}

	@Test
	void isRejectedAsAPendingExitOfAnotherProduct() {
		// Given a pending movement of units that leave, and another product
		StockMovement movement = pending(QuantityChangeMother.exitOf(1));
		ProductId anotherProduct = ProductIdMother.random();

		// When a pending exit of the other product is required
		// Then it is rejected
		assertRejectedAsOfAnotherProduct(anotherProduct, movement,
				() -> movement.validatePendingExitOf(anotherProduct));
	}

	@Test
	void isRejectedAsAPendingExitWhenItIsNotPending() {
		// Given a confirmed movement of units that leave
		StockMovement movement = StockMovementMother.withStatus(pending(QuantityChangeMother.exitOf(1)),
				StockMovementStatus.CONFIRMED);

		// When a pending exit is required
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement,
				() -> movement.validatePendingExitOf(movement.productId()));
	}

	@Test
	void isRejectedAsAPendingExitWhenItsUnitsEnter() {
		// Given a pending movement of units that enter
		StockMovement movement = pending(QuantityChangeMother.entryOf(1));

		// When a pending exit is required
		// Then it is rejected
		assertRejectedAsNotAnExit(movement, () -> movement.validatePendingExitOf(movement.productId()));
	}

	@Test
	void confirmChangesOnlyTheStatusAndTheLastUpdate() {
		// Given a stored pending movement, created before now
		StockMovement movement = StockMovementMother.withVersion(StockMovementMother
				.withCreatedAt(pending(QuantityChangeMother.exitOf(1)), CreatedAtMother.random()), VersionMother.stored());

		// When it is confirmed now
		StockMovement confirmed = movement.confirm(InstantMother.fixedClock());

		// Then it is in that status since now, and everything else is as it was
		assertChangedTo(StockMovementStatus.CONFIRMED, InstantMother.now(), movement, confirmed);
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
	void confirmRejectsAMovementThatIsNotPending(StockMovementStatus status) {
		// Given a movement that is not pending
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.random(), status);

		// When it is confirmed
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement,
				() -> movement.confirm(InstantMother.fixedClock()));
	}

	@Test
	void cancelChangesOnlyTheStatusAndTheLastUpdate() {
		// Given a stored pending movement, created before now
		StockMovement movement = StockMovementMother.withVersion(StockMovementMother
				.withCreatedAt(pending(QuantityChangeMother.exitOf(1)), CreatedAtMother.random()), VersionMother.stored());

		// When it is cancelled now
		StockMovement cancelled = movement.cancel(InstantMother.fixedClock());

		// Then it is in that status since now, and everything else is as it was
		assertChangedTo(StockMovementStatus.CANCELLED, InstantMother.now(), movement, cancelled);
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
	void cancelRejectsAMovementThatIsNotPending(StockMovementStatus status) {
		// Given a movement that is not pending
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.random(), status);

		// When it is cancelled
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement,
				() -> movement.cancel(InstantMother.fixedClock()));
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

	@Test
	void rejectsMissingUpdatedAt() {
		// When a movement is rebuilt without the moment of its last update
		// Then it is rejected
		assertRejectedAsMissing("updatedAt",
				() -> StockMovementMother.withUpdatedAt(StockMovementMother.random(), null));
	}

	@Test
	void rejectsALastUpdateBeforeTheCreation() {
		// Given a movement created now, and a moment before
		StockMovement movement = StockMovementMother.random();
		UpdatedAt before = UpdatedAtMother.at(InstantMother.now().minusSeconds(1));

		// When it is rebuilt as updated at that moment
		// Then it is rejected
		assertRejectedAsUpdatedBeforeCreated(before, movement.createdAt(),
				() -> StockMovementMother.withUpdatedAt(movement, before));
	}

	private static StockMovement pending(QuantityChange change) {
		return StockMovementMother.withStatus(StockMovementMother.withChange(StockMovementMother.random(), change),
				StockMovementStatus.PENDING);
	}

}

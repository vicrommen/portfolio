package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertAnotherAdjustment;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertChangedTo;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertEmits;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsConflicting;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsInsufficient;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsNotPending;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsUpdatedBeforeCreated;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertRejectedAsWithoutStock;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertSameAdjustment;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStockUnits;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertUnchanged;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentApplied;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentCancelled;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentConfirmed;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentReserved;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustedStockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class AdjustmentTest {

	private final Clock clock = InstantMother.fixedClock();
	private final Stock first = StockMother.withUnits(StockMother.random(), 10, 3);
	private final Stock second = StockMother.withUnits(StockMother.random(), 5, 0);

	@Test
	void adjustChangesTheUnitsOfEveryStockAndIsConfirmed() {
		// Given 5 units that enter a stock, and 2 that leave another one
		AdjustmentId id = AdjustmentIdMother.random();
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(5),
				second, QuantityChangeMother.exitOf(2));

		// When the stocks are adjusted
		Adjustment adjustment = Adjustment.adjust(id, changes, List.of(first, second), clock).value();

		// Then the adjustment is confirmed, and each stock has its new units
		assertCreatedFrom(id, AdjustmentStatus.CONFIRMED, changes, InstantMother.now(), adjustment);
		assertStockUnits(first.id(), 15, 3, adjustment);
		assertStockUnits(second.id(), 3, 0, adjustment);
	}

	@Test
	void adjustEmitsAdjustmentApplied() {
		// Given some units that enter a stock
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(5));

		// When the stock is adjusted
		Result<Adjustment, AdjustmentEvent> result = Adjustment.adjust(AdjustmentIdMother.random(), changes,
				List.of(first), clock);

		// Then an event records it, with the changes
		assertEmits(AdjustmentApplied.class, result);
	}

	@Test
	void reserveSetsApartTheUnitsOfEveryStockAndIsPending() {
		// Given some units that leave two stocks
		AdjustmentId id = AdjustmentIdMother.random();
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.exitOf(4),
				second, QuantityChangeMother.exitOf(2));

		// When they are reserved
		Adjustment adjustment = Adjustment.reserve(id, changes, List.of(first, second), clock).value();

		// Then the adjustment is pending, and the units are still in stock, but reserved
		assertCreatedFrom(id, AdjustmentStatus.PENDING, changes, InstantMother.now(), adjustment);
		assertStockUnits(first.id(), 10, 7, adjustment);
		assertStockUnits(second.id(), 5, 2, adjustment);
	}

	@Test
	void reserveEmitsAdjustmentReserved() {
		// Given some units that leave a stock
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.exitOf(4));

		// When they are reserved
		Result<Adjustment, AdjustmentEvent> result = Adjustment.reserve(AdjustmentIdMother.random(), changes,
				List.of(first), clock);

		// Then an event records it, with the changes
		assertEmits(AdjustmentReserved.class, result);
	}

	@Test
	void isRejectedWhenOnlyOneStockHasEnoughUnits() {
		// Given more units than one of the two stocks has
		AdjustmentId id = AdjustmentIdMother.random();
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.exitOf(1),
				second, QuantityChangeMother.exitOf(6));

		// When they are adjusted or reserved
		// Then the whole adjustment is rejected
		assertRejectedAsInsufficient(() -> Adjustment.adjust(id, changes, List.of(first, second), clock));
		assertRejectedAsInsufficient(() -> Adjustment.reserve(id, changes, List.of(first, second), clock));
	}

	@Test
	void isRejectedWhenAProductHasNoStock() {
		// Given the changes of two products
		AdjustmentId id = AdjustmentIdMother.random();
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.exitOf(1),
				second, QuantityChangeMother.exitOf(1));

		// When only one of them has a stock
		// Then the adjustment is rejected, naming the other product
		assertRejectedAsWithoutStock(second.id(), () -> Adjustment.adjust(id, changes, List.of(first), clock));
	}

	@Test
	void confirmTakesTheReservedUnitsFromTheStocks() {
		// Given a pending adjustment of 2 units, reserved in a stock of 10 with 3 reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);
		Adjustment pending = AdjustmentMother.pendingExitOf(2, stock);

		// When it is confirmed
		Adjustment confirmed = pending.confirm(clock).value();

		// Then its units are neither in stock nor reserved
		assertChangedTo(AdjustmentStatus.CONFIRMED, InstantMother.now(), pending, confirmed);
		assertStockUnits(stock.productId(), 8, 1, confirmed);
	}

	@Test
	void confirmEmitsAdjustmentConfirmed() {
		// Given a pending adjustment
		Adjustment pending = AdjustmentMother.pendingExitOf(2, AdjustedStockMother.withUnits(10, 3));

		// When it is confirmed
		Result<Adjustment, AdjustmentEvent> result = pending.confirm(clock);

		// Then an event records it, with the changes
		assertEmits(AdjustmentConfirmed.class, result);
	}

	@Test
	void cancelMakesTheReservedUnitsAvailableAgain() {
		// Given a pending adjustment of 2 units, reserved in a stock of 10 with 3 reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);
		Adjustment pending = AdjustmentMother.pendingExitOf(2, stock);

		// When it is cancelled
		Adjustment cancelled = pending.cancel(clock).value();

		// Then its units are still in stock, and no longer reserved
		assertChangedTo(AdjustmentStatus.CANCELLED, InstantMother.now(), pending, cancelled);
		assertStockUnits(stock.productId(), 10, 1, cancelled);
	}

	@Test
	void cancelEmitsAdjustmentCancelled() {
		// Given a pending adjustment
		Adjustment pending = AdjustmentMother.pendingExitOf(2, AdjustedStockMother.withUnits(10, 3));

		// When it is cancelled
		Result<Adjustment, AdjustmentEvent> result = pending.cancel(clock);

		// Then an event records it, with the changes
		assertEmits(AdjustmentCancelled.class, result);
	}

	@Test
	void confirmChangesNothingWhenItIsAlreadyConfirmed() {
		// Given a confirmed adjustment
		Adjustment adjustment = AdjustmentMother.withStatus(AdjustmentMother.random(), AdjustmentStatus.CONFIRMED);

		// When it is confirmed again
		Result<Adjustment, AdjustmentEvent> result = adjustment.confirm(clock);

		// Then it is the same, and no event is emitted
		assertUnchanged(adjustment, result);
	}

	@Test
	void cancelChangesNothingWhenItIsAlreadyCancelled() {
		// Given a cancelled adjustment
		Adjustment adjustment = AdjustmentMother.withStatus(AdjustmentMother.random(), AdjustmentStatus.CANCELLED);

		// When it is cancelled again
		Result<Adjustment, AdjustmentEvent> result = adjustment.cancel(clock);

		// Then it is the same, and no event is emitted
		assertUnchanged(adjustment, result);
	}

	@Test
	void confirmIsRejectedWhenItIsCancelled() {
		// Given a cancelled adjustment
		Adjustment adjustment = AdjustmentMother.withStatus(AdjustmentMother.random(), AdjustmentStatus.CANCELLED);

		// When it is confirmed
		// Then it is rejected because of its status
		assertRejectedAsNotPending(AdjustmentStatus.CANCELLED, () -> adjustment.confirm(clock));
	}

	@Test
	void cancelIsRejectedWhenItIsConfirmed() {
		// Given a confirmed adjustment
		Adjustment adjustment = AdjustmentMother.withStatus(AdjustmentMother.random(), AdjustmentStatus.CONFIRMED);

		// When it is cancelled
		// Then it is rejected because of its status
		assertRejectedAsNotPending(AdjustmentStatus.CONFIRMED, () -> adjustment.cancel(clock));
	}

	@Test
	void acceptsTheSameChangesAsARepeatedOperation() {
		// Given an adjustment that was already applied
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(5));
		Adjustment adjustment = Adjustment.adjust(AdjustmentIdMother.random(), changes, List.of(first), clock).value();

		// When the same changes are requested with its id
		// Then they are accepted
		assertThatCode(() -> adjustment
				.validateSameChanges(AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(5))))
				.doesNotThrowAnyException();
	}

	@Test
	void rejectsOtherChangesAsAConflictingOperation() {
		// Given an adjustment that was already applied
		StockChanges changes = AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(5));
		Adjustment adjustment = Adjustment.adjust(AdjustmentIdMother.random(), changes, List.of(first), clock).value();

		// When other units, or another product, are requested with its id
		// Then they are rejected as a conflict
		assertRejectedAsConflicting(adjustment.id(), () -> adjustment
				.validateSameChanges(AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(6))));
		assertRejectedAsConflicting(adjustment.id(), () -> adjustment
				.validateSameChanges(AdjustmentMother.changesOf(second, QuantityChangeMother.entryOf(5))));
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
		assertRejectedAsMissing("stocks", () -> AdjustmentMother.withStocks(adjustment, null));
		assertRejectedAsMissing("createdAt", () -> AdjustmentMother.withCreatedAt(adjustment, null));
		assertRejectedAsMissing("updatedAt", () -> AdjustmentMother.withUpdatedAt(adjustment, null));
	}

	@Test
	void rejectsAnUpdateBeforeTheCreation() {
		// Given an adjustment created in the past, and a moment before
		Adjustment adjustment = AdjustmentMother.random();
		UpdatedAt before = UpdatedAtMother.at(InstantMother.past().minusSeconds(1));

		// When it is rebuilt as updated at that moment
		// Then it is rejected
		assertRejectedAsUpdatedBeforeCreated(before, adjustment.createdAt(),
				() -> AdjustmentMother.withUpdatedAt(adjustment, before));
	}

}

package com.vromero.portfolio.inventory_service.stock.domain;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.AvailableQuantityAssertions.assertHasValue;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ReservedQuantityAssertions.assertRejectedAsAboveQuantity;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ReservedQuantityAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertAdjusted;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertAdjustedEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertAnotherStock;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertCancelled;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertConfirmed;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertHasQuantity;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertHasNoVersion;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRegistered;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRegisteredEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsAlreadyRegistered;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsInsufficient;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsLimitExceeded;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsMovementOfAnotherProduct;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsUpdatedBeforeCreated;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRenamed;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRenamedEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertReservationCancelledEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertReservationConfirmedEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertReserved;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertReservedEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameStock;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertUnchanged;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsNotAnExit;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockMovementAssertions.assertRejectedAsNotInStatus;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class StockTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void registerCreatesAStockWithoutUnits() {
		// Given a product
		ProductId productId = ProductIdMother.random();
		ProductName productName = ProductNameMother.random();

		// When its stock is registered
		Stock stock = Stock.register(productId, productName, clock).value();

		// Then it is the stock of that product, without units, created and updated now
		assertRegistered(productId, productName, InstantMother.now(), stock);
	}

	@Test
	void registerEmitsStockRegisteredWithTheStockData() {
		// When a stock is registered
		Result<Stock, StockEvent> result = Stock.register(ProductIdMother.random(), ProductNameMother.random(), clock);

		// Then the change is recorded by a StockRegistered event with the data of the stock
		assertRegisteredEvent(result);
	}

	@Test
	void registerRejectsMissingProductId() {
		// When a stock is registered without product id
		// Then it is rejected
		assertRejectedAsMissing("productId", () -> Stock.register(null, ProductNameMother.random(), clock));
	}

	@Test
	void registerRejectsMissingProductName() {
		// When a stock is registered without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> Stock.register(ProductIdMother.random(), null, clock));
	}

	@Test
	void registerAgainWithTheSameNameChangesNothing() {
		// Given a stock with units
		Stock stock = StockMother.random();

		// When it is registered again with the same product name
		Result<Stock, StockEvent> result = stock.registerAgain(stock.productName());

		// Then it is the same stock, with its units, and nothing is emitted
		assertUnchanged(stock, result);
	}

	@Test
	void registerAgainRejectsAnotherName() {
		// Given a stock and another product name
		Stock stock = StockMother.withProductName(StockMother.random(), ProductNameMother.withValue("Running shoes"));
		ProductName another = ProductNameMother.withValue("Backpack");

		// When it is registered again with the other name
		// Then it is rejected as already registered
		assertRejectedAsAlreadyRegistered(stock, another, () -> stock.registerAgain(another));
	}

	@Test
	void registerAgainRejectsMissingProductName() {
		// Given a stock
		Stock stock = StockMother.random();

		// When it is registered again without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> stock.registerAgain(null));
	}

	@Test
	void renameChangesTheProductName() {
		// Given a stock and another product name
		Stock stock = StockMother.random();
		ProductName newName = ProductNameMother.withValue("Backpack");

		// When it is renamed
		Result<Stock, StockEvent> result = stock.rename(newName, clock);

		// Then it has the new name, is updated now and keeps everything else, also its units and its version
		assertRenamed(stock, newName, InstantMother.now(), result);
	}

	@Test
	void renameEmitsStockRenamed() {
		// Given a stock
		Stock stock = StockMother.random();

		// When it is renamed
		Result<Stock, StockEvent> result = stock.rename(ProductNameMother.withValue("Backpack"), clock);

		// Then the change is recorded by a StockRenamed event with the new name
		assertRenamedEvent(result);
	}

	@Test
	void renameWithTheSameNameChangesNothing() {
		// Given a stock
		Stock stock = StockMother.random();

		// When it is renamed with the name it already has
		Result<Stock, StockEvent> result = stock.rename(stock.productName(), clock);

		// Then it is the same stock, and nothing is emitted
		assertUnchanged(stock, result);
	}

	@Test
	void renameRejectsMissingProductName() {
		// Given a stock
		Stock stock = StockMother.random();

		// When it is renamed without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> stock.rename(null, clock));
	}

	@Test
	void isTheSameStockWhenIdsAreEqualWhateverItsState() {
		// Given a stock
		Stock stock = StockMother.random();

		// When another one has the same id but a different quantity
		Stock otherState = StockMother.withQuantity(stock, QuantityMother.of(stock.quantity().value() + 1));

		// Then both are the same stock
		assertSameStock(stock, otherState);
	}

	@Test
	void isAnotherStockWhenIdsDiffer() {
		// Given a stock
		Stock stock = StockMother.random();

		// When another one has the same state but a different id
		Stock otherId = StockMother.withId(stock, ProductIdMother.random());

		// Then they are different stocks
		assertAnotherStock(stock, otherId);
	}

	@Test
	void acceptsStockWithoutVersion() {
		// When a stock that has never been stored is created without version
		Stock stock = StockMother.withVersion(StockMother.random(), null);

		// Then it has none
		assertHasNoVersion(stock);
	}

	@Test
	void rejectsMissingId() {
		// When a stock is rebuilt without id
		// Then it is rejected
		assertRejectedAsMissing("productId", () -> StockMother.withId(StockMother.random(), null));
	}

	@Test
	void rejectsMissingProductName() {
		// When a stock is rebuilt without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> StockMother.withProductName(StockMother.random(), null));
	}

	@Test
	void rejectsMissingQuantity() {
		// When a stock is rebuilt without quantity
		// Then it is rejected
		assertRejectedAsMissing("quantity", () -> StockMother.withQuantity(StockMother.random(), null));
	}

	@Test
	void rejectsMissingReserved() {
		// When a stock is rebuilt without its reserved units
		// Then it is rejected
		assertRejectedAsMissing("reserved", () -> StockMother.withReserved(StockMother.random(), null));
	}

	@Test
	void rejectsMoreUnitsReservedThanInStock() {
		// When a stock of 3 units is rebuilt with 4 reserved
		// Then it is rejected
		assertRejectedAsAboveQuantity(4, 3, () -> StockMother.withUnits(StockMother.random(), 3, 4));
	}

	@Test
	void hasAvailableTheUnitsThatAreNotReserved() {
		// Given a stock of 10 units, 3 of them reserved
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);

		// When its available units are read
		AvailableQuantity available = stock.available();

		// Then there are 7
		assertHasValue(7, available);
	}

	@Test
	void rejectsMissingCreatedAt() {
		// When a stock is rebuilt without creation moment
		// Then it is rejected
		assertRejectedAsMissing("createdAt", () -> StockMother.withCreatedAt(StockMother.random(), null));
	}

	@Test
	void rejectsMissingUpdatedAt() {
		// When a stock is rebuilt without update moment
		// Then it is rejected
		assertRejectedAsMissing("updatedAt", () -> StockMother.withUpdatedAt(StockMother.random(), null));
	}

	@Test
	void rejectsUpdateBeforeCreation() {
		// Given a stock and a moment before its creation
		Stock stock = StockMother.random();
		UpdatedAt before = UpdatedAtMother.at(stock.createdAt().value().minusSeconds(1));

		// When the stock is rebuilt as updated at that moment
		// Then it is rejected
		assertRejectedAsUpdatedBeforeCreated(before, stock.createdAt(),
				() -> StockMother.withUpdatedAt(stock, before));
	}

	@Test
	void adjustAddsTheUnitsThatEnter() {
		// Given a stock of 3 units and a movement of 5 that enter
		Stock stock = StockMother.withQuantity(StockMother.random(), QuantityMother.of(3));
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.entryOf(5));

		// When the stock is adjusted by the movement
		Result<Stock, StockEvent> result = stock.adjust(movement);

		// Then it has 8, is updated at the moment of the movement and keeps everything else
		assertAdjusted(stock, QuantityMother.of(8), movement, result);
	}

	@Test
	void adjustRemovesTheUnitsThatLeave() {
		// Given a stock of 3 units and a movement of 2 that leave
		Stock stock = StockMother.withQuantity(StockMother.random(), QuantityMother.of(3));
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.exitOf(2));

		// When the stock is adjusted by the movement
		Result<Stock, StockEvent> result = stock.adjust(movement);

		// Then it has 1, is updated at the moment of the movement and keeps everything else
		assertAdjusted(stock, QuantityMother.of(1), movement, result);
	}

	@Test
	void adjustEmitsStockAdjusted() {
		// Given a stock and a movement of its product
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.random());

		// When the stock is adjusted by the movement
		Result<Stock, StockEvent> result = stock.adjust(movement);

		// Then the change is recorded by a StockAdjusted event with the movement
		assertAdjustedEvent(movement, result);
	}

	@Test
	void adjustDoesNotModifyTheOriginalStock() {
		// Given a stock
		Stock stock = StockMother.random();
		Quantity quantity = stock.quantity();

		// When it is adjusted
		stock.adjust(StockMovementMother.of(stock, QuantityChangeMother.random()));

		// Then the original keeps its quantity
		assertHasQuantity(quantity, stock);
	}

	@Test
	void adjustRejectsMoreUnitsLeavingThanTheStockHas() {
		// Given a stock and a movement of one unit more than it has
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.exitOfMoreThan(stock.quantity()));

		// When it is adjusted
		// Then it is rejected as insufficient
		assertRejectedAsInsufficient(stock, movement, () -> stock.adjust(movement));
	}

	@Test
	void adjustRemovesEveryAvailableUnit() {
		// Given a stock of 10 units, 3 of them reserved, and a movement of the other 7 that leave
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.exitOf(7));

		// When the stock is adjusted by the movement
		Result<Stock, StockEvent> result = stock.adjust(movement);

		// Then only the reserved ones are left
		assertAdjusted(stock, QuantityMother.of(3), movement, result);
	}

	@Test
	void adjustRejectsReservedUnitsLeaving() {
		// Given a stock of 10 units, 3 of them reserved, and a movement of 8 that leave
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.exitOf(8));

		// When it is adjusted
		// Then it is rejected as insufficient, with the 7 available
		assertRejectedAsInsufficient(stock, movement, () -> stock.adjust(movement));
	}

	@Test
	void adjustRejectsMoreUnitsEnteringThanTheStockCanHold() {
		// Given a stock with the maximum of units, and a movement of one more that enters
		Stock stock = StockMother.withQuantity(StockMother.random(), QuantityMother.of(Integer.MAX_VALUE));
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.entryOf(1));

		// When it is adjusted
		// Then it is rejected for exceeding the maximum
		assertRejectedAsLimitExceeded(stock, movement, () -> stock.adjust(movement));
	}

	@Test
	void adjustRejectsAMovementOfAnotherProduct() {
		// Given a stock and a movement of another product
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother.random();

		// When the stock is adjusted by the movement
		// Then it is rejected
		assertRejectedAsMovementOfAnotherProduct(stock, movement, () -> stock.adjust(movement));
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
	void adjustRejectsAMovementThatIsNotConfirmed(StockMovementStatus status) {
		// Given a stock and a movement of its product that is not confirmed
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother
				.withStatus(StockMovementMother.of(stock, QuantityChangeMother.exitOf(1)), status);

		// When the stock is adjusted by the movement
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.CONFIRMED, movement, () -> stock.adjust(movement));
	}

	@Test
	void adjustRemovesUnitsWithoutChangingTheReservedOnes() {
		// Given a stock of 10 units, 3 of them reserved, and a movement of 2 that leave
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.exitOf(2));

		// When the stock is adjusted by the movement
		Result<Stock, StockEvent> result = stock.adjust(movement);

		// Then it has 8 units, with the same ones reserved
		assertAdjusted(stock, QuantityMother.of(8), movement, result);
	}

	@Test
	void adjustRejectsMissingMovement() {
		// Given a stock
		Stock stock = StockMother.random();

		// When it is adjusted without a movement
		// Then it is rejected
		assertRejectedAsMissing("movement", () -> stock.adjust(null));
	}

	@Test
	void reserveSetsUnitsApartWithoutTakingThemFromTheStock() {
		// Given a stock of 10 units, 3 of them reserved, and a pending movement of 2
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);

		// When its units are reserved
		Result<Stock, StockEvent> result = stock.reserve(movement);

		// Then 5 are reserved, and the stock still has 10
		assertReserved(stock, 5, movement, result);
	}

	@Test
	void reserveSetsApartEveryAvailableUnit() {
		// Given a stock of 10 units, 3 of them reserved, and a pending movement of the other 7
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 7);

		// When its units are reserved
		Result<Stock, StockEvent> result = stock.reserve(movement);

		// Then every unit is reserved
		assertReserved(stock, 10, movement, result);
	}

	@Test
	void reserveEmitsStockReserved() {
		// Given a stock and a pending movement of its product
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 1);

		// When its units are reserved
		Result<Stock, StockEvent> result = stock.reserve(movement);

		// Then the change is recorded by a StockReserved event with the movement
		assertReservedEvent(movement, result);
	}

	@Test
	void reserveRejectsMoreUnitsThanTheAvailableOnes() {
		// Given a stock of 10 units, 3 of them reserved, and a pending movement of 8
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 8);

		// When its units are reserved
		// Then it is rejected as insufficient, with the 7 available
		assertRejectedAsInsufficient(stock, movement, () -> stock.reserve(movement));
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
	void reserveRejectsAMovementThatIsNotPending(StockMovementStatus status) {
		// Given a stock and a movement of its product that is not pending
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.pendingExitOf(stock, 1), status);

		// When its units are reserved
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement, () -> stock.reserve(movement));
	}

	@Test
	void reserveRejectsUnitsThatEnter() {
		// Given a stock with reserved units, and a pending movement of units that enter
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 5);
		StockMovement movement = StockMovementMother.withStatus(
				StockMovementMother.of(stock, QuantityChangeMother.entryOf(2)), StockMovementStatus.PENDING);

		// When its units are reserved
		// Then it is rejected, instead of releasing units that are reserved
		assertRejectedAsNotAnExit(movement, () -> stock.reserve(movement));
	}

	@Test
	void reserveRejectsAMovementOfAnotherProduct() {
		// Given a stock and a pending movement of another product
		Stock stock = StockMother.random();
		StockMovement movement = StockMovementMother
				.withProductId(StockMovementMother.pendingExitOf(stock, 1), ProductIdMother.random());

		// When its units are reserved
		// Then it is rejected
		assertRejectedAsMovementOfAnotherProduct(stock, movement, () -> stock.reserve(movement));
	}

	@Test
	void reserveRejectsMissingMovement() {
		// Given a stock
		Stock stock = StockMother.random();

		// When units are reserved without a movement
		// Then it is rejected
		assertRejectedAsMissing("movement", () -> stock.reserve(null));
	}

	@Test
	void confirmTakesTheReservedUnitsFromTheStock() {
		// Given a stock of 10 units, 3 of them reserved, and the pending movement that reserved 2 of those
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);

		// When the movement is confirmed
		Result<Stock, StockEvent> result = stock.confirm(movement, InstantMother.fixedClock());

		// Then 8 are left, 1 of them reserved, and the stock is updated now
		assertConfirmed(stock, 8, 1, InstantMother.now(), result);
	}

	@Test
	void confirmTakesEveryUnitWhenAllOfThemAreReserved() {
		// Given a stock of 3 units without any available, and the pending movement that reserved them
		Stock stock = StockMother.withUnits(StockMother.random(), 3, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 3);

		// When the movement is confirmed
		Result<Stock, StockEvent> result = stock.confirm(movement, InstantMother.fixedClock());

		// Then there are no units left
		assertConfirmed(stock, 0, 0, InstantMother.now(), result);
	}

	@Test
	void confirmEmitsStockReservationConfirmed() {
		// Given a stock with reserved units and their pending movement
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);

		// When the movement is confirmed
		Result<Stock, StockEvent> result = stock.confirm(movement, InstantMother.fixedClock());

		// Then the change is recorded by a StockReservationConfirmed event with the movement
		assertReservationConfirmedEvent(movement, result);
	}

	@Test
	void confirmRejectsMoreUnitsThanTheReservedOnes() {
		// Given a stock of 10 units, 3 of them reserved, and a pending movement of 4
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 4);

		// When the movement is confirmed
		// Then it is rejected: there would be one reserved unit less than zero
		assertRejectedAsNegative(-1, () -> stock.confirm(movement, InstantMother.fixedClock()));
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
	void confirmRejectsAMovementThatIsNotPending(StockMovementStatus status) {
		// Given a stock with reserved units, and a movement of its product that is not pending
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.pendingExitOf(stock, 2), status);

		// When it is confirmed
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement,
				() -> stock.confirm(movement, InstantMother.fixedClock()));
	}

	@Test
	void confirmRejectsUnitsThatEnter() {
		// Given a stock with reserved units, and a pending movement of units that enter
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.withStatus(
				StockMovementMother.of(stock, QuantityChangeMother.entryOf(2)), StockMovementStatus.PENDING);

		// When it is confirmed
		// Then it is rejected
		assertRejectedAsNotAnExit(movement, () -> stock.confirm(movement, InstantMother.fixedClock()));
	}

	@Test
	void confirmRejectsAMovementOfAnotherProduct() {
		// Given a stock with reserved units, and a pending movement of another product
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother
				.withProductId(StockMovementMother.pendingExitOf(stock, 2), ProductIdMother.random());

		// When it is confirmed
		// Then it is rejected
		assertRejectedAsMovementOfAnotherProduct(stock, movement,
				() -> stock.confirm(movement, InstantMother.fixedClock()));
	}

	@Test
	void confirmRejectsMissingMovement() {
		// Given a stock
		Stock stock = StockMother.random();

		// When a missing movement is confirmed
		// Then it is rejected
		assertRejectedAsMissing("movement", () -> stock.confirm(null, InstantMother.fixedClock()));
	}

	@Test
	void cancelMakesTheReservedUnitsAvailableAgain() {
		// Given a stock of 10 units, 3 of them reserved, and the pending movement that reserved 2 of those
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);

		// When the movement is cancelled
		Result<Stock, StockEvent> result = stock.cancel(movement, InstantMother.fixedClock());

		// Then only 1 is reserved, the stock still has 10, and it is updated now
		assertCancelled(stock, 1, InstantMother.now(), result);
	}

	@Test
	void cancelEmitsStockReservationCancelled() {
		// Given a stock with reserved units and their pending movement
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);

		// When the movement is cancelled
		Result<Stock, StockEvent> result = stock.cancel(movement, InstantMother.fixedClock());

		// Then the change is recorded by a StockReservationCancelled event with the movement
		assertReservationCancelledEvent(movement, result);
	}

	@Test
	void cancelRejectsMoreUnitsThanTheReservedOnes() {
		// Given a stock of 10 units, 3 of them reserved, and a pending movement of 4
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 4);

		// When the movement is cancelled
		// Then it is rejected: there would be one reserved unit less than zero
		assertRejectedAsNegative(-1, () -> stock.cancel(movement, InstantMother.fixedClock()));
	}

	@ParameterizedTest
	@EnumSource(value = StockMovementStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
	void cancelRejectsAMovementThatIsNotPending(StockMovementStatus status) {
		// Given a stock with reserved units, and a movement of its product that is not pending
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.withStatus(StockMovementMother.pendingExitOf(stock, 2), status);

		// When it is cancelled
		// Then it is rejected
		assertRejectedAsNotInStatus(StockMovementStatus.PENDING, movement,
				() -> stock.cancel(movement, InstantMother.fixedClock()));
	}

	@Test
	void cancelRejectsUnitsThatEnter() {
		// Given a stock with reserved units, and a pending movement of units that enter
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.withStatus(
				StockMovementMother.of(stock, QuantityChangeMother.entryOf(2)), StockMovementStatus.PENDING);

		// When it is cancelled
		// Then it is rejected
		assertRejectedAsNotAnExit(movement, () -> stock.cancel(movement, InstantMother.fixedClock()));
	}

	@Test
	void cancelRejectsAMovementOfAnotherProduct() {
		// Given a stock with reserved units, and a pending movement of another product
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother
				.withProductId(StockMovementMother.pendingExitOf(stock, 2), ProductIdMother.random());

		// When it is cancelled
		// Then it is rejected
		assertRejectedAsMovementOfAnotherProduct(stock, movement,
				() -> stock.cancel(movement, InstantMother.fixedClock()));
	}

	@Test
	void cancelRejectsMissingMovement() {
		// Given a stock
		Stock stock = StockMother.random();

		// When a missing movement is cancelled
		// Then it is rejected
		assertRejectedAsMissing("movement", () -> stock.cancel(null, InstantMother.fixedClock()));
	}

}

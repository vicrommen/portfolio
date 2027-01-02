package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertAnotherStock;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertAvailable;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertRejectedAsInsufficient;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertRejectedAsLimitExceeded;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertRejectedAsNotAnExit;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertSameStock;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustedStockAssertions.assertUnits;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustedStockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;

class AdjustedStockTest {

	@Test
	void isCreatedFromAStock() {
		// Given a stock of 10 units, 3 of them reserved
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);

		// When it is seen as an adjusted stock
		AdjustedStock adjusted = AdjustedStock.of(stock);

		// Then it is of the same product, with the same units
		assertCreatedFrom(stock, adjusted);
	}

	@Test
	void hasAvailableTheUnitsThatAreNotReserved() {
		// When a stock has 10 units, 3 of them reserved
		// Then the other 7 are available
		assertAvailable(7, AdjustedStockMother.withUnits(10, 3));
	}

	@Test
	void rejectsMissingParts() {
		// Given a stock
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When one of its parts is missing
		// Then it is rejected, naming the part
		assertRejectedAsMissing("productId", () -> AdjustedStockMother.withProductId(stock, null));
		assertRejectedAsMissing("quantity", () -> AdjustedStockMother.withQuantity(stock, null));
		assertRejectedAsMissing("reserved", () -> AdjustedStockMother.withReserved(stock, null));
	}

	@Test
	void isTheSameStockWhenProductsAreEqualWhateverItsUnits() {
		// Given a stock
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When another one is of the same product, with other units
		AdjustedStock otherUnits = AdjustedStockMother.withQuantity(stock, Quantity.of(5));

		// Then both are the same stock
		assertSameStock(stock, otherUnits);
	}

	@Test
	void isAnotherStockWhenProductsDiffer() {
		// Given a stock
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When another one has the same units, of another product
		AdjustedStock otherProduct = AdjustedStockMother.withProductId(stock, ProductIdMother.random());

		// Then they are different stocks
		assertAnotherStock(stock, otherProduct);
	}

	@Test
	void adjustAddsTheUnitsThatEnter() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When 5 units enter
		AdjustedStock updated = stock.adjust(QuantityChangeMother.entryOf(5));

		// Then they are in stock, and the reserved ones are the same
		assertUnits(stock, 15, 3, updated);
	}

	@Test
	void adjustRemovesTheUnitsThatLeave() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When the 7 available units leave
		AdjustedStock updated = stock.adjust(QuantityChangeMother.exitOf(7));

		// Then only the reserved ones are left
		assertUnits(stock, 3, 3, updated);
	}

	@Test
	void adjustRejectsReservedUnitsLeaving() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When 8 units leave
		// Then it is rejected, since only 7 are available
		assertRejectedAsInsufficient(stock, 7, -8, () -> stock.adjust(QuantityChangeMother.exitOf(8)));
	}

	@Test
	void adjustRejectsMoreUnitsThanTheStockCanHold() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When more units enter than it can hold
		// Then it is rejected
		assertRejectedAsLimitExceeded(() -> stock.adjust(QuantityChangeMother.entryOf(Quantity.MAXIMUM)));
	}

	@Test
	void reserveSetsUnitsApartWithoutTakingThemFromTheStock() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When the 7 available units are reserved
		AdjustedStock updated = stock.reserve(QuantityChangeMother.exitOf(7));

		// Then they are still in stock, but reserved
		assertUnits(stock, 10, 10, updated);
	}

	@Test
	void reserveRejectsMoreUnitsThanTheAvailableOnes() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When 8 units are reserved
		// Then it is rejected, since only 7 are available
		assertRejectedAsInsufficient(stock, 7, -8, () -> stock.reserve(QuantityChangeMother.exitOf(8)));
	}

	@Test
	void reserveRejectsUnitsThatEnter() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When a unit that enters is reserved
		// Then it is rejected
		assertRejectedAsNotAnExit(1, () -> stock.reserve(QuantityChangeMother.entryOf(1)));
	}

	@Test
	void confirmTakesTheReservedUnitsFromTheStock() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When 2 of the reserved units are confirmed
		AdjustedStock updated = stock.confirm(QuantityChangeMother.exitOf(2));

		// Then they are neither in stock nor reserved
		assertUnits(stock, 8, 1, updated);
	}

	@Test
	void confirmTakesEveryUnitWhenAllOfThemAreReserved() {
		// Given a stock of 10 units, all of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 10);

		// When all of them are confirmed
		AdjustedStock updated = stock.confirm(QuantityChangeMother.exitOf(10));

		// Then the stock has no units, and none reserved
		assertUnits(stock, 0, 0, updated);
	}

	@Test
	void releaseMakesTheReservedUnitsAvailableAgain() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When 2 of the reserved units are released
		AdjustedStock updated = stock.release(QuantityChangeMother.exitOf(2));

		// Then they are still in stock, and no longer reserved
		assertUnits(stock, 10, 1, updated);
	}

	@Test
	void revertReturnsToTheStockTheUnitsThatLeft() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When the exit of 2 units is reverted
		AdjustedStock updated = stock.revert(QuantityChangeMother.exitOf(2));

		// Then they are in stock again, and the reserved ones are the same
		assertUnits(stock, 12, 3, updated);
	}

	@Test
	void revertTakesFromTheStockTheUnitsThatEntered() {
		// Given a stock of 10 units, 3 of them reserved
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);

		// When the entry of 2 units is reverted
		AdjustedStock updated = stock.revert(QuantityChangeMother.entryOf(2));

		// Then they are no longer in stock, and the reserved ones are the same
		assertUnits(stock, 8, 3, updated);
	}

}

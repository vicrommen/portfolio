package com.vromero.portfolio.inventory_service.stock.domain.change;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockChangesAssertions.assertChangesOnly;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockChangesAssertions.assertDoesNotMatch;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockChangesAssertions.assertHasChange;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockChangesAssertions.assertMatches;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockChangesAssertions.assertRejectedAsWithoutStock;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions.assertRejectedAsEmpty;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNotEquals;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockChangesMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;

class StockChangesTest {

	private final Stock first = StockMother.random();
	private final Stock second = StockMother.random();

	@Test
	void holdsTheChangeOfEachProduct() {
		// When the changes of two stocks are created
		StockChanges changes = StockChangesMother.of(first, 5, second, -2);

		// Then they hold the change of each one, and of no other
		assertChangesOnly(List.of(first, second), changes);
		assertHasChange(5, first, changes);
		assertHasChange(-2, second, changes);
	}

	@Test
	void holdsTheUnitsThatLeaveAsNegativeChanges() {
		// When the changes of 2 units that leave a stock are created
		StockChanges changes = StockChangesMother.exitOf(first, 2);

		// Then its change is negative
		assertHasChange(-2, first, changes);
	}

	@Test
	void rejectsMissingUnitsThatLeave() {
		// When the changes of units that leave are created with a product without them
		// Then they are rejected
		assertRejectedAsNull("change", () -> StockChanges.exitsOf(StockChangesMother.withoutChange()));
	}

	@Test
	void rejectsMissingChanges() {
		// When they are created from nothing
		// Then they are rejected
		assertRejectedAsNull("changes", () -> StockChanges.of(null));
	}

	@Test
	void rejectsNoChanges() {
		// When they are created without any change
		// Then they are rejected
		assertRejectedAsEmpty("changes", () -> StockChanges.of(Map.of()));
	}

	@Test
	void rejectsAMissingProduct() {
		// When they are created with a change without its product
		// Then they are rejected
		assertRejectedAsNull("productId", () -> StockChanges.of(StockChangesMother.withoutProduct()));
	}

	@Test
	void rejectsAMissingChange() {
		// When they are created with a product without its change
		// Then they are rejected
		assertRejectedAsNull("change", () -> StockChanges.of(StockChangesMother.withoutChange()));
	}

	@Test
	void acceptsTheStocksOfEveryProduct() {
		// Given the changes of two stocks
		StockChanges changes = StockChangesMother.of(first, 5, second, -2);

		// When both stocks are found
		// Then they are accepted
		assertThatCode(() -> changes.validateEveryProductHasStock(List.of(first, second))).doesNotThrowAnyException();
	}

	@Test
	void rejectsAProductWithoutStock() {
		// Given the changes of two stocks
		StockChanges changes = StockChangesMother.of(first, 5, second, -2);

		// When only the first one is found
		// Then they are rejected, naming the product of the other one
		assertRejectedAsWithoutStock(second.id(), () -> changes.validateEveryProductHasStock(List.of(first)));
	}

	@Test
	void matchesTheMovementsOfTheSameProductsAndUnits() {
		// Given the changes of two stocks
		StockChanges changes = StockChangesMother.of(first, 5, second, -2);

		// When they are compared with movements of the same products and units, in another order
		List<StockMovement> movements = List.of(exitOf(second, 2), entryOf(first, 5));

		// Then they match
		assertMatches(movements, changes);
	}

	@Test
	void doesNotMatchMovementsOfOtherUnits() {
		// Given the change of a stock
		StockChanges changes = StockChangesMother.of(first, 5);

		// When it is compared with a movement of the same product and other units
		// Then they do not match
		assertDoesNotMatch(List.of(entryOf(first, 4)), changes);
	}

	@Test
	void doesNotMatchMovementsOfFewerProducts() {
		// Given the changes of two stocks
		StockChanges changes = StockChangesMother.of(first, 5, second, -2);

		// When they are compared with the movement of only one of them
		// Then they do not match
		assertDoesNotMatch(List.of(entryOf(first, 5)), changes);
	}

	@Test
	void areEqualWhenProductsAndUnitsAreEqual() {
		// When two are created from the same products and units
		// Then they are equal
		assertEquals(StockChangesMother.of(first, 5), StockChangesMother.of(first, 5));
	}

	@Test
	void areDifferentWhenUnitsDiffer() {
		// When two are created from the same product and other units
		// Then they are different
		assertNotEquals(StockChangesMother.of(first, 5), StockChangesMother.of(first, 4));
	}

	private static StockMovement entryOf(Stock stock, int units) {
		return StockMovementMother.of(stock, QuantityChangeMother.entryOf(units));
	}

	private static StockMovement exitOf(Stock stock, int units) {
		return StockMovementMother.of(stock, QuantityChangeMother.exitOf(units));
	}

}

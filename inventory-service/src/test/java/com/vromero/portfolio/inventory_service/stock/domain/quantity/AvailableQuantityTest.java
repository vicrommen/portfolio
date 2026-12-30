package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.AvailableQuantityAssertions.assertCovers;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.AvailableQuantityAssertions.assertDoesNotCover;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.AvailableQuantityAssertions.assertHasValue;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.AvailableQuantityAssertions.assertRejectedAsNegative;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.AvailableQuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ReservedQuantityMother;

class AvailableQuantityTest {

	@Test
	void hasTheUnitsThatAreNotReserved() {
		// Given 10 units in stock, 3 of them reserved
		// When the available ones are calculated
		AvailableQuantity available = AvailableQuantity.of(QuantityMother.of(10), ReservedQuantityMother.of(3));

		// Then there are 7
		assertHasValue(7, available);
	}

	@Test
	void hasNoUnitsWhenEveryOneIsReserved() {
		// Given 3 units in stock, all of them reserved
		// When the available ones are calculated
		AvailableQuantity available = AvailableQuantity.of(QuantityMother.of(3), ReservedQuantityMother.of(3));

		// Then there are none
		assertHasValue(0, available);
	}

	@Test
	void rejectsMoreUnitsReservedThanInStock() {
		// Given 3 units in stock and 4 reserved
		// When the available ones are calculated
		// Then it is rejected for being below zero
		assertRejectedAsNegative(-1,
				() -> AvailableQuantity.of(QuantityMother.of(3), ReservedQuantityMother.of(4)));
	}

	@Test
	void coversUnitsThatEnter() {
		// Given no units available
		AvailableQuantity available = AvailableQuantityMother.of(0);

		// When units enter
		// Then the units cover the change
		assertCovers(QuantityChangeMother.entryOf(1), available);
	}

	@Test
	void coversEveryUnitLeaving() {
		// Given 3 units available
		AvailableQuantity available = AvailableQuantityMother.of(3);

		// When all of them leave
		// Then the units cover the change
		assertCovers(QuantityChangeMother.exitOf(3), available);
	}

	@Test
	void doesNotCoverMoreUnitsLeavingThanTheAvailableOnes() {
		// Given 3 units available
		AvailableQuantity available = AvailableQuantityMother.of(3);

		// When 4 leave
		// Then the units do not cover the change
		assertDoesNotCover(QuantityChangeMother.exitOf(4), available);
	}

}

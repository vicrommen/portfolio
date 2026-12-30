package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertCovers;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertDoesNotCover;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertExceededBy;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertHasValue;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertNotExceededBy;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ReservedQuantityMother;

class QuantityTest {

	@Test
	void acceptsZero() {
		// Given a quantity of zero: the product is out of stock
		int value = QuantityMother.zero();

		// When a Quantity is created from it
		Quantity quantity = Quantity.of(value);

		// Then it holds that value
		assertHasValue(value, quantity);
	}

	@Test
	void zeroHasNoUnits() {
		// When a Quantity of zero is created
		Quantity quantity = Quantity.zero();

		// Then it has no units
		assertHasValue(QuantityMother.zero(), quantity);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing Quantity
		Quantity quantity = QuantityMother.random();

		// When another Quantity is created with the same value
		Quantity sameValue = Quantity.of(quantity.value());

		// Then both are equal
		assertEquals(quantity, sameValue);
	}

	@Test
	void rejectsNegativeValue() {
		// Given a negative quantity
		int value = QuantityMother.negativeValue();

		// When a Quantity is created from it
		// Then it is rejected for being below zero
		assertRejectedAsNegative(value, () -> Quantity.of(value));
	}

	@Test
	void createsNothingFromNull() {
		// When a Quantity is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> Quantity.of(null));
	}

	@Test
	void growsWhenUnitsEnter() {
		// Given a quantity of 3
		Quantity quantity = QuantityMother.of(3);

		// When 2 units enter
		Quantity changed = quantity.apply(QuantityChangeMother.entryOf(2));

		// Then there are 5
		assertHasValue(5, changed);
	}

	@Test
	void shrinksWhenUnitsLeave() {
		// Given a quantity of 3
		Quantity quantity = QuantityMother.of(3);

		// When 2 units leave
		Quantity changed = quantity.apply(QuantityChangeMother.exitOf(2));

		// Then there is 1
		assertHasValue(1, changed);
	}

	@Test
	void isZeroWhenEveryUnitLeaves() {
		// Given a quantity
		Quantity quantity = QuantityMother.random();

		// When every unit leaves
		Quantity changed = quantity.apply(QuantityChangeMother.exitOfAll(quantity));

		// Then there are none
		assertHasValue(QuantityMother.zero(), changed);
	}

	@Test
	void rejectsMoreUnitsLeavingThanItHas() {
		// Given a quantity and a change of one unit more than it has
		Quantity quantity = QuantityMother.random();
		QuantityChange change = QuantityChangeMother.exitOfMoreThan(quantity);

		// When the change is applied
		// Then it is rejected: there would be one unit less than zero
		assertRejectedAsNegative(-1, () -> quantity.apply(change));
	}

	@Test
	void coversUnitsThatEnter() {
		// Given a quantity of zero
		Quantity quantity = Quantity.zero();

		// When units enter
		// Then it covers the change
		assertCovers(QuantityChangeMother.entryOf(1), quantity);
	}

	@Test
	void coversEveryUnitLeaving() {
		// Given a quantity
		Quantity quantity = QuantityMother.random();

		// When every unit leaves
		// Then it covers the change
		assertCovers(QuantityChangeMother.exitOfAll(quantity), quantity);
	}

	@Test
	void doesNotCoverMoreUnitsLeavingThanItHas() {
		// Given a quantity
		Quantity quantity = QuantityMother.random();

		// When one unit more than it has leaves
		// Then it does not cover the change
		assertDoesNotCover(QuantityChangeMother.exitOfMoreThan(quantity), quantity);
	}

	@Test
	void isExceededByMoreUnitsThanItsMaximum() {
		// Given a quantity with room for one unit
		Quantity quantity = QuantityMother.of(Integer.MAX_VALUE - 1);

		// When two units enter
		// Then they exceed it
		assertExceededBy(QuantityChangeMother.entryOf(2), quantity);
	}

	@Test
	void isNotExceededByTheUnitsThatReachItsMaximum() {
		// Given a quantity with room for one unit
		Quantity quantity = QuantityMother.of(Integer.MAX_VALUE - 1);

		// When one unit enters
		// Then it does not exceed it
		assertNotExceededBy(QuantityChangeMother.entryOf(1), quantity);
	}

	@Test
	void hasFewerUnitsWithoutTheReservedOnes() {
		// Given a quantity of 10
		Quantity quantity = QuantityMother.of(10);

		// When 3 reserved units are left out
		Quantity available = quantity.without(ReservedQuantityMother.of(3));

		// Then there are 7
		assertHasValue(7, available);
	}

	@Test
	void rejectsMissingChange() {
		// Given a quantity
		Quantity quantity = QuantityMother.random();

		// When a missing change is applied
		// Then it is rejected
		assertRejectedAsNull("change", () -> quantity.apply(null));
	}

}

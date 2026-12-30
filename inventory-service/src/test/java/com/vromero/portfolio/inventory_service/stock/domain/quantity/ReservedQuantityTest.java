package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ReservedQuantityAssertions.assertHasValue;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ReservedQuantityAssertions.assertRejectedAsAboveQuantity;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ReservedQuantityAssertions.assertRejectedAsNegative;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ReservedQuantityMother;

class ReservedQuantityTest {

	@Test
	void keepsItsValue() {
		// When a reserved quantity is created
		ReservedQuantity reserved = ReservedQuantity.of(2);

		// Then it has that value
		assertHasValue(2, reserved);
	}

	@Test
	void zeroHasNoUnits() {
		// When no units are reserved
		// Then its value is zero
		assertHasValue(0, ReservedQuantity.zero());
	}

	@Test
	void isMissingWithoutValue() {
		// When it is created without a value
		// Then there is none
		assertThat(ReservedQuantity.of(null)).isNull();
	}

	@Test
	void rejectsANegativeValue() {
		// Given a negative number of units
		int value = ReservedQuantityMother.negativeValue();

		// When it is created from it
		// Then it is rejected
		assertRejectedAsNegative(value, () -> ReservedQuantity.of(value));
	}

	@Test
	void growsWhenUnitsAreReserved() {
		// Given 3 units reserved
		// When 2 more that will leave are reserved
		ReservedQuantity reserved = ReservedQuantityMother.of(3).reserve(QuantityChangeMother.exitOf(2));

		// Then there are 5
		assertHasValue(5, reserved);
	}

	@Test
	void shrinksWhenUnitsAreReleased() {
		// Given 3 units reserved
		// When 2 of them are released
		ReservedQuantity reserved = ReservedQuantityMother.of(3).release(QuantityChangeMother.exitOf(2));

		// Then there is 1
		assertHasValue(1, reserved);
	}

	@Test
	void rejectsReleasingMoreUnitsThanTheReservedOnes() {
		// Given 3 units reserved
		ReservedQuantity reserved = ReservedQuantityMother.of(3);

		// When 4 are released
		// Then it is rejected: there would be one unit less than zero
		assertRejectedAsNegative(-1, () -> reserved.release(QuantityChangeMother.exitOf(4)));
	}

	@Test
	void acceptsEveryUnitInStock() {
		// Given as many units reserved as in stock
		ReservedQuantity reserved = ReservedQuantityMother.of(3);

		// When they are compared
		// Then they are accepted
		assertThatCode(() -> reserved.validateNotAbove(QuantityMother.of(3))).doesNotThrowAnyException();
	}

	@Test
	void rejectsMoreUnitsThanInStock() {
		// Given one unit reserved more than in stock
		ReservedQuantity reserved = ReservedQuantityMother.of(4);

		// When they are compared
		// Then they are rejected
		assertRejectedAsAboveQuantity(4, 3, () -> reserved.validateNotAbove(QuantityMother.of(3)));
	}

}

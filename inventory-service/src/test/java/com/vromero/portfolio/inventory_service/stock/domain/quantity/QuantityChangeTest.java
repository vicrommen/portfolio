package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityChangeAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityChangeAssertions.assertHasValue;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityChangeAssertions.assertRejectedAsZero;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;

class QuantityChangeTest {

	@ParameterizedTest
	@ValueSource(ints = { 1, -1 })
	void acceptsUnitsThatEnterOrLeave(int value) {
		// When a QuantityChange is created from a positive or a negative number
		QuantityChange change = QuantityChange.of(value);

		// Then it holds that value
		assertHasValue(value, change);
	}

	@ParameterizedTest
	@ValueSource(ints = { 2, -2 })
	void isReversedToTheSameUnitsInTheOtherDirection(int value) {
		// When a QuantityChange is reversed
		QuantityChange reversed = QuantityChange.of(value).reversed();

		// Then it has the same units in the other direction
		assertHasValue(-value, reversed);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing QuantityChange
		QuantityChange change = QuantityChangeMother.random();

		// When another QuantityChange is created with the same value
		QuantityChange sameValue = QuantityChange.of(change.value());

		// Then both are equal
		assertEquals(change, sameValue);
	}

	@Test
	void rejectsZero() {
		// Given a change of zero units
		int value = QuantityChangeMother.zero();

		// When a QuantityChange is created from it
		// Then it is rejected as zero
		assertRejectedAsZero(() -> QuantityChange.of(value));
	}

	@Test
	void createsNothingFromNull() {
		// When a QuantityChange is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> QuantityChange.of(null));
	}

}

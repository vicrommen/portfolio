package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.QuantityAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.QuantityAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.QuantityAssertions.assertRejectedAsBelowMinimum;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;

class QuantityTest {

	@Test
	void acceptsTheMinimum() {
		// Given the minimum quantity
		int value = QuantityMother.minimum();

		// When a Quantity is created from it
		Quantity quantity = Quantity.of(value);

		// Then it holds that value
		assertHasValue(value, quantity);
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
	void rejectsValueBelowTheMinimum() {
		// Given a quantity of zero
		int value = QuantityMother.belowMinimum();

		// When a Quantity is created from it
		// Then it is rejected as too small
		assertRejectedAsBelowMinimum(value, () -> Quantity.of(value));
	}

	@Test
	void createsNothingFromNull() {
		// When a Quantity is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> Quantity.of(null));
	}

	@Test
	void addsAnotherQuantity() {
		// Given a quantity of 3 and another of 2
		Quantity three = QuantityMother.of(3);
		Quantity two = QuantityMother.of(2);

		// When they are added
		Quantity sum = three.add(two);

		// Then the result is 5
		assertHasValue(5, sum);
	}

}

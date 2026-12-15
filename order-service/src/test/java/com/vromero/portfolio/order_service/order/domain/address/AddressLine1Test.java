package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine1Assertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine1Assertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine1Assertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine1Assertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine1Assertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.AddressLine1Mother;

class AddressLine1Test {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = AddressLine1Mother.validValueWithSurroundingSpaces();

		// When an AddressLine1 is created from it
		AddressLine1 created = AddressLine1.of(value);

		// Then it holds the value without them
		assertHasValue(AddressLine1Mother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = AddressLine1Mother.valueOfMaximumLength();

		// When an AddressLine1 is created from it
		AddressLine1 created = AddressLine1.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an AddressLine1
		AddressLine1 existing = AddressLine1Mother.random();

		// When another one is created with the same value
		AddressLine1 sameValue = AddressLine1.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When an AddressLine1 is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> AddressLine1.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = AddressLine1Mother.blankValue();

		// When an AddressLine1 is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> AddressLine1.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = AddressLine1Mother.tooLongValue();

		// When an AddressLine1 is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> AddressLine1.of(value));
	}

	@Test
	void rejectsLineBreaks() {
		// Given a value with a line break
		String value = AddressLine1Mother.multiLineValue();

		// When an AddressLine1 is created from it
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(() -> AddressLine1.of(value));
	}

}

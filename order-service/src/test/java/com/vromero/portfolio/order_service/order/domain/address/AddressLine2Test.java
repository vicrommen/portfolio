package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine2Assertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine2Assertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine2Assertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine2Assertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLine2Assertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.AddressLine2Mother;

class AddressLine2Test {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = AddressLine2Mother.validValueWithSurroundingSpaces();

		// When an AddressLine2 is created from it
		AddressLine2 created = AddressLine2.of(value);

		// Then it holds the value without them
		assertHasValue(AddressLine2Mother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = AddressLine2Mother.valueOfMaximumLength();

		// When an AddressLine2 is created from it
		AddressLine2 created = AddressLine2.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an AddressLine2
		AddressLine2 existing = AddressLine2Mother.random();

		// When another one is created with the same value
		AddressLine2 sameValue = AddressLine2.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When an AddressLine2 is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> AddressLine2.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = AddressLine2Mother.blankValue();

		// When an AddressLine2 is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> AddressLine2.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = AddressLine2Mother.tooLongValue();

		// When an AddressLine2 is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> AddressLine2.of(value));
	}

	@Test
	void rejectsLineBreaks() {
		// Given a value with a line break
		String value = AddressLine2Mother.multiLineValue();

		// When an AddressLine2 is created from it
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(() -> AddressLine2.of(value));
	}

}

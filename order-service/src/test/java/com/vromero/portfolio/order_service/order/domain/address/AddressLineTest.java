package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLineAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLineAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLineAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLineAssertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressLineAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.AddressLineMother;

class AddressLineTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = AddressLineMother.validValueWithSurroundingSpaces();

		// When a AddressLine is created from it
		AddressLine created = AddressLine.of(value);

		// Then it holds the value without them
		assertHasValue(AddressLineMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = AddressLineMother.valueOfMaximumLength();

		// When a AddressLine is created from it
		AddressLine created = AddressLine.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a AddressLine
		AddressLine existing = AddressLineMother.random();

		// When another one is created with the same value
		AddressLine sameValue = AddressLine.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a AddressLine is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> AddressLine.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = AddressLineMother.blankValue();

		// When a AddressLine is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> AddressLine.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = AddressLineMother.tooLongValue();

		// When a AddressLine is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> AddressLine.of(value));
	}

	@Test
	void rejectsLineBreaks() {
		// Given a value with a line break
		String value = AddressLineMother.multiLineValue();

		// When a AddressLine is created from it
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(() -> AddressLine.of(value));
	}

}

package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.CityAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.CityAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.CityAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.CityAssertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.order_service.utils.assertions.order.CityAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.CityMother;

class CityTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = CityMother.validValueWithSurroundingSpaces();

		// When a City is created from it
		City created = City.of(value);

		// Then it holds the value without them
		assertHasValue(CityMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = CityMother.valueOfMaximumLength();

		// When a City is created from it
		City created = City.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a City
		City existing = CityMother.random();

		// When another one is created with the same value
		City sameValue = City.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a City is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> City.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = CityMother.blankValue();

		// When a City is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> City.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = CityMother.tooLongValue();

		// When a City is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> City.of(value));
	}

	@Test
	void rejectsLineBreaks() {
		// Given a value with a line break
		String value = CityMother.multiLineValue();

		// When a City is created from it
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(() -> City.of(value));
	}

}

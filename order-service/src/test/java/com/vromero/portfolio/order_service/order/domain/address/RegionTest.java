package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.RegionAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RegionAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.RegionAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.RegionAssertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.order_service.utils.assertions.order.RegionAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.RegionMother;

class RegionTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = RegionMother.validValueWithSurroundingSpaces();

		// When a Region is created from it
		Region created = Region.of(value);

		// Then it holds the value without them
		assertHasValue(RegionMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = RegionMother.valueOfMaximumLength();

		// When a Region is created from it
		Region created = Region.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a Region
		Region existing = RegionMother.random();

		// When another one is created with the same value
		Region sameValue = Region.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a Region is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> Region.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = RegionMother.blankValue();

		// When a Region is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> Region.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = RegionMother.tooLongValue();

		// When a Region is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> Region.of(value));
	}

	@Test
	void rejectsLineBreaks() {
		// Given a value with a line break
		String value = RegionMother.multiLineValue();

		// When a Region is created from it
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(() -> Region.of(value));
	}

}

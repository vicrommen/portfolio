package com.vromero.portfolio.catalog_service.product.domain.detail;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.DescriptionAssertions.assertEquals;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.DescriptionAssertions.assertHasValue;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.DescriptionAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.DescriptionAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;

class DescriptionTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = DescriptionMother.validValueWithSurroundingSpaces();

		// When a Description is created from it
		Description created = Description.of(value);

		// Then it holds the value without them
		assertHasValue(DescriptionMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = DescriptionMother.valueOfMaximumLength();

		// When a Description is created from it
		Description created = Description.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a Description
		Description existing = DescriptionMother.random();

		// When another one is created with the same value
		Description sameValue = Description.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a Description is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> Description.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = DescriptionMother.blankValue();

		// When a Description is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> Description.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = DescriptionMother.tooLongValue();

		// When a Description is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> Description.of(value));
	}

	@Test
	void acceptsLineBreaks() {
		// Given a value with a line break
		String value = DescriptionMother.multiLineValue();

		// When a Description is created from it
		Description created = Description.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

}

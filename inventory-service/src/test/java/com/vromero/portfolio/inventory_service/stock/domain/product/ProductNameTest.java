package com.vromero.portfolio.inventory_service.stock.domain.product;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductNameAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductNameAssertions.assertHasValue;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductNameAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductNameAssertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductNameAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;

class ProductNameTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = ProductNameMother.validValueWithSurroundingSpaces();

		// When a ProductName is created from it
		ProductName created = ProductName.of(value);

		// Then it holds the value without them
		assertHasValue(ProductNameMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = ProductNameMother.valueOfMaximumLength();

		// When a ProductName is created from it
		ProductName created = ProductName.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a ProductName
		ProductName existing = ProductNameMother.random();

		// When another one is created with the same value
		ProductName sameValue = ProductName.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a ProductName is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> ProductName.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = ProductNameMother.blankValue();

		// When a ProductName is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> ProductName.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = ProductNameMother.tooLongValue();

		// When a ProductName is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> ProductName.of(value));
	}

	@Test
	void rejectsLineBreaks() {
		// Given a value with a line break
		String value = ProductNameMother.multiLineValue();

		// When a ProductName is created from it
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(() -> ProductName.of(value));
	}

}

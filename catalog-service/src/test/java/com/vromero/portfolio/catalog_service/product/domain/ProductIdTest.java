package com.vromero.portfolio.catalog_service.product.domain;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductIdAssertions.assertEquals;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductIdAssertions.assertIsVersion4;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductIdAssertions.assertNotEquals;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;

class ProductIdTest {

	@Test
	void generatesVersion4Id() {
		// When a ProductId is generated
		ProductId productId = ProductId.generate();

		// Then its value is a version 4 UUID
		assertIsVersion4(productId);
	}

	@Test
	void generatesDifferentIds() {
		// When two ProductIds are generated
		ProductId first = ProductId.generate();
		ProductId second = ProductId.generate();

		// Then they are not equal
		assertNotEquals(first, second);
	}

	@Test
	void createsFromUuid() {
		// Given a valid UUID
		UUID value = ProductIdMother.validValue();

		// When a ProductId is created from it
		ProductId productId = ProductId.of(value);

		// Then it holds that value
		assertCreatedFrom(value, productId);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing ProductId
		ProductId productId = ProductIdMother.random();

		// When another ProductId is created with the same value
		ProductId sameValue = ProductIdMother.withValue(productId.value());

		// Then both are equal
		assertEquals(productId, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a ProductId is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> ProductId.of((UUID) null));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = ProductIdMother.nonVersion4Value();

		// When a ProductId is created from it
		// Then it is rejected because of its version
		assertRejectedAsNotVersion4(value, () -> ProductId.of(value));
	}

}

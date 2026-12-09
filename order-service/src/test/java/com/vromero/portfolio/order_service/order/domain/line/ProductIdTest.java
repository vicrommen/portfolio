package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.ProductIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.order_service.utils.assertions.order.ProductIdAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.ProductIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;

class ProductIdTest {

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

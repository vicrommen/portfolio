package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.CustomerIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.order_service.utils.assertions.order.CustomerIdAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.CustomerIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;

class CustomerIdTest {

	@Test
	void createsFromUuid() {
		// Given a valid UUID
		UUID value = CustomerIdMother.validValue();

		// When a CustomerId is created from it
		CustomerId customerId = CustomerId.of(value);

		// Then it holds that value
		assertCreatedFrom(value, customerId);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing CustomerId
		CustomerId customerId = CustomerIdMother.random();

		// When another CustomerId is created with the same value
		CustomerId sameValue = CustomerIdMother.withValue(customerId.value());

		// Then both are equal
		assertEquals(customerId, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a CustomerId is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> CustomerId.of((UUID) null));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = CustomerIdMother.nonVersion4Value();

		// When a CustomerId is created from it
		// Then it is rejected because of its version
		assertRejectedAsNotVersion4(value, () -> CustomerId.of(value));
	}

}

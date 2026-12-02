package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertIsVersion4;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertRejectedAsMalformed;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertRejectedAsNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;

class OrderIdTest {

	@Test
	void generatesVersion4Id() {
		// When an OrderId is generated
		OrderId orderId = OrderId.generate();

		// Then its value is a version 4 UUID
		assertIsVersion4(orderId);
	}

	@Test
	void generatesDifferentIds() {
		// When two OrderIds are generated
		OrderId first = OrderId.generate();
		OrderId second = OrderId.generate();

		// Then they are not equal
		assertNotEquals(first, second);
	}

	@Test
	void createsFromUuid() {
		// Given a valid UUID
		UUID value = OrderIdMother.validValue();

		// When an OrderId is created from it
		OrderId orderId = OrderId.of(value);

		// Then it holds that value
		assertCreatedFrom(value, orderId);
	}

	@Test
	void createsFromString() {
		// Given a string with a valid UUID
		String value = OrderIdMother.validValueAsString();

		// When an OrderId is created from it
		OrderId orderId = OrderId.of(value);

		// Then it holds that value
		assertCreatedFrom(value, orderId);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing OrderId
		OrderId orderId = OrderIdMother.random();

		// When another OrderId is created with the same value
		OrderId sameValue = OrderIdMother.withValue(orderId.value());

		// Then both are equal
		assertEquals(orderId, sameValue);
	}

	@Test
	void rejectsNullUuid() {
		// When an OrderId is created from a null UUID
		// Then it is rejected as null
		assertRejectedAsNull(() -> OrderId.of((UUID) null));
	}

	@Test
	void rejectsNullString() {
		// When an OrderId is created from a null string
		// Then it is rejected as null
		assertRejectedAsNull(() -> OrderId.of((String) null));
	}

	@Test
	void rejectsMalformedString() {
		// Given a string with an invalid UUID format
		String value = OrderIdMother.malformedValue();

		// When an OrderId is created from it
		// Then it is rejected as malformed
		assertRejectedAsMalformed(value, () -> OrderId.of(value));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = OrderIdMother.nonVersion4Value();

		// When an OrderId is created from it
		// Then it is rejected because of its version
		assertRejectedAsNotVersion4(value, () -> OrderId.of(value));
	}

}

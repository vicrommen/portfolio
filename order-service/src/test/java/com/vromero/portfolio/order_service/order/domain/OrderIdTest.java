package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertIsVersion4;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderIdAssertions.assertRejected;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;

class OrderIdTest {

	@Test
	void generatesVersion4Id() {
		assertIsVersion4(OrderId.generate());
	}

	@Test
	void generatesDifferentIds() {
		assertNotEquals(OrderId.generate(), OrderId.generate());
	}

	@Test
	void createsFromUuid() {
		UUID value = OrderIdMother.validValue();

		assertCreatedFrom(value, OrderId.of(value));
	}

	@Test
	void createsFromString() {
		String value = OrderIdMother.validValueAsString();

		assertCreatedFrom(value, OrderId.of(value));
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		OrderId orderId = OrderIdMother.random();

		assertEquals(orderId, OrderIdMother.withValue(orderId.value()));
	}

	@Test
	void rejectsNullUuid() {
		assertRejected(() -> OrderId.of((UUID) null), "OrderId must not be null");
	}

	@Test
	void rejectsNullString() {
		assertRejected(() -> OrderId.of((String) null), "OrderId must not be null");
	}

	@Test
	void rejectsMalformedString() {
		String value = OrderIdMother.malformedValue();

		assertRejected(() -> OrderId.of(value), "OrderId is not a valid UUID: " + value);
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		UUID value = OrderIdMother.nonVersion4Value();

		assertRejected(() -> OrderId.of(value), "OrderId must be a version 4 UUID, but was version 3");
	}

}

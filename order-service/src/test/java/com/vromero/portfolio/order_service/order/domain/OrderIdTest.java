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
		assertRejectedAsNull(() -> OrderId.of((UUID) null));
	}

	@Test
	void rejectsNullString() {
		assertRejectedAsNull(() -> OrderId.of((String) null));
	}

	@Test
	void rejectsMalformedString() {
		String value = OrderIdMother.malformedValue();

		assertRejectedAsMalformed(value, () -> OrderId.of(value));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		UUID value = OrderIdMother.nonVersion4Value();

		assertRejectedAsNotVersion4(value, () -> OrderId.of(value));
	}

}

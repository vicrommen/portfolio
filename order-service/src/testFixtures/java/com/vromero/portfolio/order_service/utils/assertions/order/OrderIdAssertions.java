package com.vromero.portfolio.order_service.utils.assertions.order;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions;

/**
 * Reusable assertions for {@link OrderId}. The generic identifier checks and rejection messages
 * come from the shared {@link IdAssertions}.
 */
public final class OrderIdAssertions {

	private OrderIdAssertions() {
	}

	public static void assertEquals(OrderId expected, OrderId actual) {
		IdAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(OrderId unexpected, OrderId actual) {
		IdAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertCreatedFrom(UUID expectedValue, OrderId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertCreatedFrom(String expectedValue, OrderId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertIsVersion4(OrderId actual) {
		IdAssertions.assertIsVersion4(actual);
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNull(OrderId.class, creation);
	}

	public static void assertRejectedAsMalformed(String value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsMalformed(OrderId.class, value, creation);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4(OrderId.class, value, creation);
	}

}

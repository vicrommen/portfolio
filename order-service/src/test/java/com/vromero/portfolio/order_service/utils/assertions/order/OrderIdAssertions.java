package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.OrderId;

/**
 * Reusable assertions for {@link OrderId}.
 */
public final class OrderIdAssertions {

	private OrderIdAssertions() {
	}

	public static void assertEquals(OrderId expected, OrderId actual) {
		assertThat(actual).isEqualTo(expected);
		assertThat(actual).hasSameHashCodeAs(expected);
	}

	public static void assertNotEquals(OrderId unexpected, OrderId actual) {
		assertThat(actual).isNotEqualTo(unexpected);
	}

	public static void assertCreatedFrom(UUID expectedValue, OrderId actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
		assertThat(actual.toString()).isEqualTo(expectedValue.toString());
	}

	public static void assertCreatedFrom(String expectedValue, OrderId actual) {
		assertCreatedFrom(UUID.fromString(expectedValue), actual);
	}

	public static void assertIsVersion4(OrderId actual) {
		assertThat(actual.value().version()).isEqualTo(4);
	}

	public static void assertRejected(ThrowingCallable creation, String expectedMessage) {
		assertThatThrownBy(creation)
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining(expectedMessage);
	}

}

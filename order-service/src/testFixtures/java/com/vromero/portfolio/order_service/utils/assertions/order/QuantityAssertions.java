package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.line.Quantity;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Quantity}. The rejection messages come from the shared assertions.
 */
public final class QuantityAssertions {

	private static final String NAME = "quantity";

	private QuantityAssertions() {
	}

	public static void assertHasValue(int expectedValue, Quantity actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertEquals(Quantity expected, Quantity actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(NAME, creation);
	}

	public static void assertRejectedAsBelowMinimum(int value, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsTooSmall(NAME, 1, value, creation);
	}

}

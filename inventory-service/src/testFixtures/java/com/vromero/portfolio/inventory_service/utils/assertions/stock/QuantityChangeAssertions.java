package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link QuantityChange}. The rejection messages come from the shared
 * assertions.
 */
public final class QuantityChangeAssertions {

	private static final String NAME = "change";

	private QuantityChangeAssertions() {
	}

	public static void assertHasValue(int expectedValue, QuantityChange actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertEquals(QuantityChange expected, QuantityChange actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertRejectedAsZero(ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsZero(NAME, creation);
	}

}

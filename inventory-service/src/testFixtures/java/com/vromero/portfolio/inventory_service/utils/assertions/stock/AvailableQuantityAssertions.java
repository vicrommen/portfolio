package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;

/**
 * Reusable assertions for {@link AvailableQuantity}.
 */
public final class AvailableQuantityAssertions {

	private static final String NAME = "available";

	private AvailableQuantityAssertions() {
	}

	public static void assertHasValue(int expectedValue, AvailableQuantity actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsNegative(int value, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsTooSmall(NAME, 0, value, creation);
	}

	/** There are enough units for the change. */
	public static void assertCovers(QuantityChange change, AvailableQuantity actual) {
		assertThat(actual.covers(change)).isTrue();
	}

	/** There are fewer units than those that leave. */
	public static void assertDoesNotCover(QuantityChange change, AvailableQuantity actual) {
		assertThat(actual.covers(change)).isFalse();
	}

}

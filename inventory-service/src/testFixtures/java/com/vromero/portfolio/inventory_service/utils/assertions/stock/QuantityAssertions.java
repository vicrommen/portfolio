package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;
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

	public static void assertRejectedAsNegative(int value, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsTooSmall(NAME, 0, value, creation);
	}

	/** There are enough units for the change. */
	public static void assertCovers(QuantityChange change, Quantity actual) {
		assertThat(actual.covers(change)).isTrue();
	}

	/** There are fewer units than those that leave. */
	public static void assertDoesNotCover(QuantityChange change, Quantity actual) {
		assertThat(actual.covers(change)).isFalse();
	}

	/** The change would leave more units than the maximum. */
	public static void assertExceededBy(QuantityChange change, Quantity actual) {
		assertThat(actual.isExceededBy(change)).isTrue();
	}

	/** The change leaves at most the maximum of units. */
	public static void assertNotExceededBy(QuantityChange change, Quantity actual) {
		assertThat(actual.isExceededBy(change)).isFalse();
	}

}

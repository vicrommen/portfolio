package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.InsufficientStockException;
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

	/** The operation is rejected because the available units are fewer than those that leave. */
	public static void assertRejectedAsInsufficient(Quantity available, QuantityChange change,
			ThrowingCallable operation) {
		assertThatThrownBy(operation).isInstanceOfSatisfying(InsufficientStockException.class, exception -> {
			assertThat(exception.code()).isEqualTo(InsufficientStockException.CODE);
			assertThat(exception.available()).isEqualTo(available);
			assertThat(exception.change()).isEqualTo(change);
		}).hasMessage("stock of " + available + " units cannot be changed by " + change);
	}

}

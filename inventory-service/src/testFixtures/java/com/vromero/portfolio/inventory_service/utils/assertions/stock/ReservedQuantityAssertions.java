package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedAboveQuantityException;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link ReservedQuantity}. The rejection messages come from the shared assertions.
 */
public final class ReservedQuantityAssertions {

	private static final String NAME = "reserved";

	private ReservedQuantityAssertions() {
	}

	public static void assertHasValue(int expectedValue, ReservedQuantity actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsNegative(int value, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsTooSmall(NAME, 0, value, creation);
	}

	/** The operation is rejected because there are more units reserved than in stock. */
	public static void assertRejectedAsAboveQuantity(int reserved, int quantity, ThrowingCallable operation) {
		ValueObjectAssertions.assertRejected(ReservedAboveQuantityException.class, ReservedAboveQuantityException.CODE,
				NAME, NAME + " must not be above quantity: " + reserved + " is above " + quantity, operation);
	}

}

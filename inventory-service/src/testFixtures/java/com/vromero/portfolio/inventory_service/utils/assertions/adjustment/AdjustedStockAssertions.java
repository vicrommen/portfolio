package com.vromero.portfolio.inventory_service.utils.assertions.adjustment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentNotAnExitException;
import com.vromero.portfolio.inventory_service.adjustment.domain.InsufficientStockException;
import com.vromero.portfolio.inventory_service.adjustment.domain.StockQuantityLimitExceededException;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link AdjustedStock}.
 */
public final class AdjustedStockAssertions {

	private AdjustedStockAssertions() {
	}

	/** It is the stock of the same product as the original one, with the expected units. */
	public static void assertUnits(AdjustedStock original, int expectedQuantity, int expectedReserved,
			AdjustedStock actual) {
		assertThat(actual.productId()).isEqualTo(original.productId());
		assertThat(actual.quantity().value()).isEqualTo(expectedQuantity);
		assertThat(actual.reserved().value()).isEqualTo(expectedReserved);
	}

	/** It is of the same product as the stock, with the same units. */
	public static void assertCreatedFrom(Stock stock, AdjustedStock actual) {
		assertThat(actual.productId()).isEqualTo(stock.id());
		assertThat(actual.quantity()).isEqualTo(stock.quantity());
		assertThat(actual.reserved()).isEqualTo(stock.reserved());
	}

	public static void assertAvailable(int expected, AdjustedStock actual) {
		assertThat(actual.available().value()).isEqualTo(expected);
	}

	/** Both are the same stock, whatever their units. */
	public static void assertSameStock(AdjustedStock expected, AdjustedStock actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherStock(AdjustedStock unexpected, AdjustedStock actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsInsufficient(AdjustedStock stock, int available, int change,
			ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOf(InsufficientStockException.class)
				.hasMessage("stock of product " + stock.productId() + " has " + available
						+ " units, so it cannot be changed by " + change);
	}

	public static void assertRejectedAsLimitExceeded(ThrowingCallable operation) {
		assertThatThrownBy(operation).isInstanceOf(StockQuantityLimitExceededException.class);
	}

	public static void assertRejectedAsNotAnExit(int change, ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(AdjustmentNotAnExitException.class,
						exception -> assertThat(exception.code()).isEqualTo("adjustment.not-an-exit"))
				.hasMessage("adjustment must have a negative change, but was " + change);
	}

}

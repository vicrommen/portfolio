package com.vromero.portfolio.catalog_service.utils.assertions.product;

import java.math.BigDecimal;
import java.util.Currency;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;

/**
 * Reusable assertions for {@link Price}. The generic amount checks and rejection messages come from
 * the shared {@link MoneyAssertions} and {@link NumbersAssertions}.
 */
public final class PriceAssertions {

	private static final String NAME = "price";

	private PriceAssertions() {
	}

	public static void assertHasAmount(String expectedAmount, Currency expectedCurrency, Price actual) {
		MoneyAssertions.assertHasAmount(expectedAmount, expectedCurrency, actual);
	}

	public static void assertEquals(Price expected, Price actual) {
		MoneyAssertions.assertEquals(expected, actual);
	}

	public static void assertRejectedAsNegative(BigDecimal amount, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsNegative(NAME, amount, creation);
	}

	public static void assertRejectedAsZero(ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsZero(NAME, creation);
	}

	public static void assertRejectedAsTooManyDecimals(int maxDecimals, Currency currency, BigDecimal amount,
			ThrowingCallable creation) {
		MoneyAssertions.assertRejectedAsTooManyDecimals(NAME, maxDecimals, currency, amount, creation);
	}

	public static void assertRejectedAsNullAmount(ThrowingCallable creation) {
		MoneyAssertions.assertRejectedAsNullAmount(NAME, creation);
	}

	public static void assertRejectedAsNullCurrency(ThrowingCallable creation) {
		MoneyAssertions.assertRejectedAsNullCurrency(NAME, creation);
	}

}

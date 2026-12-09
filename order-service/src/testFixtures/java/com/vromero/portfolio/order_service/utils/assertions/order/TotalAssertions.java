package com.vromero.portfolio.order_service.utils.assertions.order;

import java.math.BigDecimal;
import java.util.Currency;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.line.Total;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;

/**
 * Reusable assertions for {@link Total}. The generic amount checks come from the shared
 * {@link MoneyAssertions}.
 */
public final class TotalAssertions {

	private TotalAssertions() {
	}

	public static void assertHasAmount(String expectedAmount, Currency expectedCurrency, Total actual) {
		MoneyAssertions.assertHasAmount(expectedAmount, expectedCurrency, actual);
	}

	public static void assertNotEquals(Money unexpected, Total actual) {
		MoneyAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsNegative(BigDecimal amount, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsNegative("total", amount, creation);
	}

	public static void assertRejectedAsNullUnitPrice(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull("unitPrice", creation);
	}

	public static void assertRejectedAsNullQuantity(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull("quantity", creation);
	}

	public static void assertRejectedAsCurrencyMismatch(Currency expected, Currency actual,
			ThrowingCallable operation) {
		MoneyAssertions.assertRejectedAsCurrencyMismatch("total", expected, actual, operation);
	}

	public static void assertRejectedAsNullTotal(ThrowingCallable operation) {
		ValidationsAssertions.assertRejectedAsNull("total", operation);
	}

}

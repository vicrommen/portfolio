package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Currency;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.money.CurrencyMismatchException;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.domain.money.TooManyDecimalsException;

/**
 * Reusable assertions for any {@link Money} subclass. The expected rejection messages are defined
 * here once, matching the validation in {@link Money}.
 */
public final class MoneyAssertions {

	private MoneyAssertions() {
	}

	/** The amount is equal to the expected one, including its number of decimals. */
	public static void assertHasAmount(String expectedAmount, Currency expectedCurrency, Money actual) {
		assertThat(actual.amount()).isEqualTo(new BigDecimal(expectedAmount));
		assertThat(actual.currency()).isEqualTo(expectedCurrency);
		assertThat(actual.toString()).isEqualTo(expectedAmount + " " + expectedCurrency.getCurrencyCode());
	}

	public static void assertEquals(Money expected, Money actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(Money unexpected, Money actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsNullAmount(String name, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(name + ".amount", creation);
	}

	public static void assertRejectedAsNullCurrency(String name, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(name + ".currency", creation);
	}

	public static void assertRejectedAsTooManyDecimals(String name, int maxDecimals, Currency currency,
			BigDecimal amount, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(TooManyDecimalsException.class, TooManyDecimalsException.CODE, name,
				name + " must have at most " + maxDecimals + " decimals in " + currency.getCurrencyCode() + ": "
						+ amount.toPlainString(),
				creation);
	}

	public static void assertRejectedAsCurrencyMismatch(String name, Currency expected, Currency actual,
			ThrowingCallable operation) {
		ValueObjectAssertions.assertRejected(CurrencyMismatchException.class, CurrencyMismatchException.CODE, name,
				name + " must be in " + expected.getCurrencyCode() + ", but was in " + actual.getCurrencyCode(),
				operation);
	}

}

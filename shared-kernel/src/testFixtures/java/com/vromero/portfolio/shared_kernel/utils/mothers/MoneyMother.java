package com.vromero.portfolio.shared_kernel.utils.mothers;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * Creates raw amounts and currencies for tests of monetary value objects.
 */
public final class MoneyMother {

	private MoneyMother() {
	}

	/** A currency with two decimals. */
	public static Currency euro() {
		return Currency.getInstance("EUR");
	}

	/** A currency without decimals. */
	public static Currency yen() {
		return Currency.getInstance("JPY");
	}

	public static BigDecimal validAmount() {
		return new BigDecimal("12.50");
	}

	/** The same amount as {@link #validAmount()}, with fewer decimals. */
	public static BigDecimal validAmountWithFewerDecimals() {
		return new BigDecimal("12.5");
	}

	public static BigDecimal zero() {
		return BigDecimal.ZERO;
	}

	public static BigDecimal negativeAmount() {
		return new BigDecimal("-0.01");
	}

	/** An amount with three decimals, one more than the euro uses. */
	public static BigDecimal amountWithTooManyDecimalsForEuro() {
		return new BigDecimal("10.001");
	}

	/** An amount with one decimal, one more than the yen uses. */
	public static BigDecimal amountWithTooManyDecimalsForYen() {
		return new BigDecimal("100.5");
	}

}

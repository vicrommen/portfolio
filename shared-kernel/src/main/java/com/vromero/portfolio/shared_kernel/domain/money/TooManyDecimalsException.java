package com.vromero.portfolio.shared_kernel.domain.money;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when an amount has more decimals than its currency uses. Amounts are never rounded.
 */
public class TooManyDecimalsException extends InvalidValueException {

	public static final String CODE = "value.too-many-decimals";

	public TooManyDecimalsException(String name, int maxDecimals, Currency currency, BigDecimal value) {
		super(CODE, name, name + " must have at most " + maxDecimals + " decimals in " + currency.getCurrencyCode()
				+ ": " + value.toPlainString());
	}

}

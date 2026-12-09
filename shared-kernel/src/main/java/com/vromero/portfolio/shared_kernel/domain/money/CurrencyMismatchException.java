package com.vromero.portfolio.shared_kernel.domain.money;

import java.util.Currency;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when two amounts that must share a currency (for example, to be added) are in different
 * currencies. Amounts are never converted.
 */
public class CurrencyMismatchException extends InvalidValueException {

	public static final String CODE = "value.currency-mismatch";

	public CurrencyMismatchException(String name, Currency expected, Currency actual) {
		super(CODE, name, name + " must be in " + expected.getCurrencyCode() + ", but was in " + actual.getCurrencyCode());
	}

}

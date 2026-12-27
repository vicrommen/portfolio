package com.vromero.portfolio.shared_kernel.domain.money;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a text that should be the code of a currency is not one.
 */
public class InvalidCurrencyException extends InvalidValueException {

	public static final String CODE = "value.invalid-currency";

	public InvalidCurrencyException(String name, String text) {
		super(CODE, name, "must be an ISO 4217 currency code, such as EUR, but was " + text);
	}

}

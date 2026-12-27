package com.vromero.portfolio.shared_kernel.domain.number;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a text that should be a decimal in plain notation cannot be read as one.
 */
public class InvalidDecimalException extends InvalidValueException {

	public static final String CODE = "value.invalid-decimal";

	public InvalidDecimalException(String name, String text) {
		super(CODE, name, "must be a decimal in plain notation, such as 12.50, but was " + text);
	}

}

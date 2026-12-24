package com.vromero.portfolio.shared_kernel.domain.number;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a text that should be an integer cannot be read as one, or is out of the range of an
 * {@link Integer}.
 */
public class InvalidIntegerException extends InvalidValueException {

	public static final String CODE = "value.invalid-integer";

	public InvalidIntegerException(String name, String text) {
		super(CODE, name, "must be an integer between " + Integer.MIN_VALUE + " and " + Integer.MAX_VALUE
				+ ", but was " + text);
	}

}

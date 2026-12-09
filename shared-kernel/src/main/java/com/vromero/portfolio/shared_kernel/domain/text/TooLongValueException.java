package com.vromero.portfolio.shared_kernel.domain.text;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a text value is longer than its size allows.
 */
public class TooLongValueException extends InvalidValueException {

	public static final String CODE = "value.too-long";

	public TooLongValueException(String name, int maxLength, int actualLength) {
		super(CODE, name, name + " must have at most " + maxLength + " characters, but had " + actualLength);
	}

}

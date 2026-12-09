package com.vromero.portfolio.shared_kernel.domain.number;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a number is below the minimum allowed for it.
 */
public class ValueTooSmallException extends InvalidValueException {

	public static final String CODE = "value.too-small";

	public ValueTooSmallException(String name, Number minimum, Number value) {
		super(CODE, name, name + " must be at least " + minimum + ", but was " + value);
	}

}

package com.vromero.portfolio.shared_kernel.domain.number;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a number that cannot be below zero is negative.
 */
public class NegativeValueException extends InvalidValueException {

	public static final String CODE = "value.negative";

	public NegativeValueException(String name, Number value) {
		super(CODE, name, name + " must not be negative: " + value);
	}

}

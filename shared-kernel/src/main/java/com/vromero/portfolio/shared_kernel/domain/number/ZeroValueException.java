package com.vromero.portfolio.shared_kernel.domain.number;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a number that cannot be zero is zero.
 */
public class ZeroValueException extends InvalidValueException {

	public static final String CODE = "value.zero";

	public ZeroValueException(String name) {
		super(CODE, name, "must not be zero");
	}

}

package com.vromero.portfolio.shared_kernel.domain.text;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a text value is empty or only whitespace.
 */
public class BlankValueException extends InvalidValueException {

	public static final String CODE = "value.blank";

	public BlankValueException(String name) {
		super(CODE, name, name + " must not be blank");
	}

}

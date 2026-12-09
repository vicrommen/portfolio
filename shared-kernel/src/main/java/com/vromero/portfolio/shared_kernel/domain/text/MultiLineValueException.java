package com.vromero.portfolio.shared_kernel.domain.text;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a single-line text value contains line breaks.
 */
public class MultiLineValueException extends InvalidValueException {

	public static final String CODE = "value.multi-line";

	public MultiLineValueException(String name) {
		super(CODE, name, name + " must be a single line");
	}

}

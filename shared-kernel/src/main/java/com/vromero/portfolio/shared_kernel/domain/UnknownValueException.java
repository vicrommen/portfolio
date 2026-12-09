package com.vromero.portfolio.shared_kernel.domain;

import java.util.List;

/**
 * Raised when a text is not one of the values of a closed set, such as the constants of an enum.
 */
public class UnknownValueException extends InvalidValueException {

	public static final String CODE = "value.unknown";

	public UnknownValueException(String name, List<String> allowed, String text) {
		super(CODE, name, name + " must be one of " + allowed + ", but was " + text);
	}

}

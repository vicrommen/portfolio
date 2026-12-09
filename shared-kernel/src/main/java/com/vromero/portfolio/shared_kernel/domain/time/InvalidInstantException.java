package com.vromero.portfolio.shared_kernel.domain.time;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a text is not an ISO-8601 instant, such as {@code 2026-01-01T00:00:00Z}.
 */
public class InvalidInstantException extends InvalidValueException {

	public static final String CODE = "value.invalid-instant";

	public InvalidInstantException(String name, String text) {
		super(CODE, name, name + " must be an ISO-8601 instant, such as 2026-01-01T00:00:00Z, but was " + text);
	}

}

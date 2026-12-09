package com.vromero.portfolio.shared_kernel.domain.time;

import java.time.Instant;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a moment that must already have happened (for example, the creation date of an
 * entity) is in the future.
 */
public class FutureValueException extends InvalidValueException {

	public static final String CODE = "value.future";

	/**
	 * @param name  public name of the value (for example, {@code "createdAt"})
	 * @param value the rejected moment
	 */
	public FutureValueException(String name, Instant value) {
		super(CODE, name, name + " must not be in the future: " + value);
	}

}

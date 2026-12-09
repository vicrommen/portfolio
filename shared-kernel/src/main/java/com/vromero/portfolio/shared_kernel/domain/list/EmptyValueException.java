package com.vromero.portfolio.shared_kernel.domain.list;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a collection that needs at least one element is empty.
 */
public class EmptyValueException extends InvalidValueException {

	public static final String CODE = "value.empty";

	public EmptyValueException(String name) {
		super(CODE, name, name + " must not be empty");
	}

}

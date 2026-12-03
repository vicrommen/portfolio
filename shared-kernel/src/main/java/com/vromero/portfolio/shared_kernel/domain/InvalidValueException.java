package com.vromero.portfolio.shared_kernel.domain;

/**
 * Raised when a value does not satisfy the rules of a domain concept, typically from the
 * constructor of a value object (including missing values).
 */
public class InvalidValueException extends DomainException {

	public InvalidValueException(String code, String message) {
		super(code, message);
	}

}

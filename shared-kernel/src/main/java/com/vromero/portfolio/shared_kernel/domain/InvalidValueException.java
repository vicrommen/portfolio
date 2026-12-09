package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;

/**
 * Raised when a value does not satisfy the rules of a domain concept, typically from the
 * constructor of a value object (including missing values).
 * <p>
 * Besides the code and the message, it carries the public name of the rejected value (ADR-0027),
 * so that callers can tell which value was rejected without parsing the message.
 */
public class InvalidValueException extends DomainException {

	private final String field;

	public InvalidValueException(String code, String field, String message) {
		super(code, message);
		this.field = Objects.requireNonNull(field, "field must not be null");
	}

	/**
	 * Public name of the rejected value, as the domain names it (for example, {@code "city"},
	 * {@code "lines[1]"} or {@code "price.amount"}).
	 */
	public String field() {
		return field;
	}

}

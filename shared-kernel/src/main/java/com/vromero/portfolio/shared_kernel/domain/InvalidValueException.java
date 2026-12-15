package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;

/**
 * Raised when a value does not satisfy the rules of a domain concept, typically from the
 * constructor of a value object (including missing values).
 * <p>
 * Besides the code and the message, it carries the public name of the rejected value (ADR-0027),
 * so that callers can tell which value was rejected without parsing the message. The message
 * always starts with that name, so that both can be placed inside the value that contains it with
 * {@link #nestIn(String)} (for example, {@code quantity} becomes {@code lines[1].quantity}).
 */
public class InvalidValueException extends DomainException {

	private final String field;
	private String parent = "";

	/**
	 * @throws IllegalArgumentException if the message does not start with the field, which is a
	 * programming error
	 */
	public InvalidValueException(String code, String field, String message) {
		super(code, message);
		this.field = Objects.requireNonNull(field, "field must not be null");
		if (!message.startsWith(field)) {
			throw new IllegalArgumentException("The message must start with the field " + field + ": " + message);
		}
	}

	/**
	 * Public name of the rejected value, as the domain names it (for example, {@code "city"},
	 * {@code "lines[1]"}, {@code "lines[1].quantity"} or {@code "price.amount"}).
	 */
	public String field() {
		return parent + field;
	}

	/** The message, starting with the {@link #field()}. */
	@Override
	public String getMessage() {
		return parent + super.getMessage();
	}

	/**
	 * Places the rejected value inside another one, by prepending the name of the other one to the
	 * field and the message: a {@code quantity} rejected in {@code lines[1]} becomes
	 * {@code lines[1].quantity}. It is called by the code that builds the parts of a value, which is
	 * the only one that knows where each part is (for example, {@code Lists.convert} gives the
	 * position of each element of a list). The same exception is kept, with its type and code.
	 */
	public void nestIn(String name) {
		Objects.requireNonNull(name, "name must not be null");
		parent = name + "." + parent;
	}

}

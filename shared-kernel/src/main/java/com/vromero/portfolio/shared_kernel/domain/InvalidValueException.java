package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;

/**
 * Raised when a value does not satisfy the rules of a domain concept, typically from the
 * constructor of a value object (including missing values).
 * <p>
 * Besides the code, it carries the public name of the rejected value (ADR-0027), so that callers can
 * tell which value was rejected without parsing the message, and the reason why it was rejected,
 * apart from the name. The message is composed from both ({@code "city must not be blank"}), so the
 * value can be named in another way ({@link #messageNaming(String)}) or placed inside the value that
 * contains it ({@link #nestIn(String)}).
 */
public class InvalidValueException extends DomainException {

	private final String field;
	private final String reason;
	private String parent = "";

	/**
	 * @param field public name of the rejected value (for example, {@code "city"})
	 * @param reason why it was rejected, to be read after its name (for example,
	 * {@code "must not be blank"})
	 */
	public InvalidValueException(String code, String field, String reason) {
		super(code, reason);
		this.field = Objects.requireNonNull(field, "field must not be null");
		this.reason = Objects.requireNonNull(reason, "reason must not be null");
	}

	/**
	 * Public name of the rejected value, as the domain names it (for example, {@code "city"},
	 * {@code "lines[1]"}, {@code "lines[1].quantity"} or {@code "price.amount"}).
	 */
	public String field() {
		return parent + field;
	}

	/** Why the value was rejected, without its name (for example, {@code "must not be blank"}). */
	public String reason() {
		return reason;
	}

	/** The message naming the rejected value with the given name: {@code "<name> <reason>"}. */
	public String messageNaming(String name) {
		return name + " " + reason;
	}

	/** The message naming the rejected value with its {@link #field()}. */
	@Override
	public String getMessage() {
		return messageNaming(field());
	}

	/**
	 * Places the rejected value inside another one, by prepending the name of the other one to the
	 * field: a {@code quantity} rejected in {@code lines[1]} becomes {@code lines[1].quantity}, and so
	 * does its message. It is called by the code that builds the parts of a value, which is the only
	 * one that knows where each part is (for example, {@code Lists.convert} gives the position of each
	 * element of a list). The same exception is kept, with its type and code.
	 */
	public void nestIn(String name) {
		Objects.requireNonNull(name, "name must not be null");
		parent = name + "." + parent;
	}

}

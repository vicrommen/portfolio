package com.vromero.portfolio.shared_kernel.domain;

/**
 * Common validations for value objects and aggregates, shared by every microservice so that the
 * same rule always behaves and reads the same (ADR-0016, ADR-0017). Error messages are named after
 * the type, and the field when there is one: {@code "OrderId must not be null"},
 * {@code "Address city must not be null"}. Text rules are in {@link Text}.
 */
public final class Validations {

	private Validations() {
	}

	/** Returns the value of the field, rejecting it if it is null. */
	public static <T> T requireNonNull(String field, T value) {
		if (value == null) {
			throw new RequiredValueException(field);
		}
		return value;
	}

}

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

	/** Returns the value, rejecting it if it is null. */
	public static <T> T requireNonNull(Class<?> type, T value) {
		if (value == null) {
			throw new IllegalArgumentException(type.getSimpleName() + " must not be null");
		}
		return value;
	}

	/** Returns the value of a field of the type, rejecting it if it is null. */
	public static <T> T requireNonNull(Class<?> type, String field, T value) {
		if (value == null) {
			throw new IllegalArgumentException(type.getSimpleName() + " " + field + " must not be null");
		}
		return value;
	}

}

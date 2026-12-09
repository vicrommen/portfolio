package com.vromero.portfolio.shared_kernel.domain;

import com.vromero.portfolio.shared_kernel.domain.text.Text;

/**
 * Common validations for value objects and aggregates, shared by every microservice so that the
 * same rule always behaves and reads the same (ADR-0016, ADR-0017). Error messages are named after
 * the type, and the field when there is one: {@code "value must not be null"},
 * {@code "Address city must not be null"}. Text rules are in {@link Text}.
 */
public final class Validations {

	private Validations() {
	}

	/** Returns the value, rejecting it if it is null. The error is named after the value's name. */
	public static <T> T requireNonNull(Value<T> value) {
		if (value.value() == null) {
			throw new RequiredValueException(value.name());
		}
		return value.value();
	}

}

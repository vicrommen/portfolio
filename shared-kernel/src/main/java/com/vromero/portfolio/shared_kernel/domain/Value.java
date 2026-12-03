package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;

/**
 * Base class of single-value value objects.
 * <p>
 * On construction, the value is first normalized by {@link #normalize(Object)} and stored, and
 * then {@link #validate()} checks it through {@link #value()}, so an invalid instance can never
 * exist. Two values are equal only if they are of the same concrete type and hold equal values.
 * <p>
 * Both methods are called from this constructor, before the subclass constructor runs:
 * implementations must only use constants, never fields of the subclass.
 *
 * @param <T> type of the wrapped value
 */
public abstract class Value<T> {

	private final T value;

	protected Value(T value) {
		this.value = normalize(value);
		validate();
	}

	/**
	 * Returns the value in its canonical form (for example, without surrounding whitespace). By
	 * default it is returned unchanged.
	 */
	protected T normalize(T value) {
		return value;
	}

	/**
	 * Checks the invariants of the stored value, read through {@link #value()}.
	 */
	protected abstract void validate();

	public final T value() {
		return value;
	}

	/** Public name of the value object, from its {@link ValueObjectName} annotation. */
	public String name() {
		return ValueObjectNames.of(getClass());
	}

	@Override
	public final boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || getClass() != other.getClass()) {
			return false;
		}
		return Objects.equals(value, ((Value<?>) other).value);
	}

	@Override
	public final int hashCode() {
		return Objects.hash(getClass(), value);
	}

	@Override
	public final String toString() {
		return String.valueOf(value);
	}

}

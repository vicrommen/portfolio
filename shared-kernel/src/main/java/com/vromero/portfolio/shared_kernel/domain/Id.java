package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Base class for every identifier in the platform.
 * <p>
 * Invariant: the value is always a non-null version 4 (random) UUID. Two identifiers are equal only
 * if they are of the same concrete type and have the same value, so an {@code OrderId} is never
 * equal to a {@code CustomerId} with the same UUID.
 */
public abstract class Id {

	private static final int UUID_VERSION = 4;

	private final UUID value;

	protected Id(UUID value) {
		this.value = validate(value);
	}

	protected Id(String value) {
		this.value = validate(parse(value));
	}

	protected static UUID newValue() {
		return UUID.randomUUID();
	}

	public UUID value() {
		return value;
	}

	private UUID parse(String value) {
		if (value == null) {
			return null;
		}
		try {
			return UUID.fromString(value);
		}
		catch (IllegalArgumentException exception) {
			throw new IllegalArgumentException(typeName() + " is not a valid UUID: " + value, exception);
		}
	}

	private UUID validate(UUID value) {
		if (value == null) {
			throw new IllegalArgumentException(typeName() + " must not be null");
		}
		if (value.version() != UUID_VERSION) {
			throw new IllegalArgumentException(typeName() + " must be a version 4 UUID, but was version "
					+ value.version() + ": " + value);
		}
		return value;
	}

	private String typeName() {
		return getClass().getSimpleName();
	}

	@Override
	public final boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || getClass() != other.getClass()) {
			return false;
		}
		return value.equals(((Id) other).value);
	}

	@Override
	public final int hashCode() {
		return Objects.hash(getClass(), value);
	}

	@Override
	public final String toString() {
		return value.toString();
	}

}

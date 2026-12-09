package com.vromero.portfolio.shared_kernel.domain.id;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Base class for every identifier in the platform.
 * <p>
 * Invariant: the value is always a non-null version 4 (random) UUID. Two identifiers are equal only
 * if they are of the same concrete type and have the same value, so an {@code OrderId} is never
 * equal to a {@code CustomerId} with the same UUID.
 */
public abstract class Id extends Value<UUID> {

	protected Id(UUID value) {
		super(value);
	}

	protected static UUID newValue() {
		return UUID.randomUUID();
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Uuid.requireVersion4(this);
	}

}

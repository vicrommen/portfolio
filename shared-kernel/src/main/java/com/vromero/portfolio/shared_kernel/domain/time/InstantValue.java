package com.vromero.portfolio.shared_kernel.domain.time;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Base class of value objects that hold a moment. The moment is stored truncated to microseconds,
 * the precision of the databases of the platform, so a value read back from persistence is equal to
 * the one that was stored (ADR-0040).
 * <p>
 * Invariant: the moment is mandatory. Subclasses may add their own rules by overriding
 * {@link #validate()} and calling it first.
 */
public abstract class InstantValue extends Value<Instant> {

	protected InstantValue(Instant value) {
		super(value);
	}

	@Override
	protected Instant normalize(Instant value) {
		return value == null ? null : value.truncatedTo(ChronoUnit.MICROS);
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
	}

}

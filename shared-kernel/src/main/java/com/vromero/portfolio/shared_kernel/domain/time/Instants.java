package com.vromero.portfolio.shared_kernel.domain.time;

import java.time.Clock;
import java.time.Instant;

import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Validations for {@link Instant} values, shared by every microservice. The current moment is read
 * from the given {@link Clock}, so callers decide which clock is used and tests can fix it.
 */
public final class Instants {

	private Instants() {
	}

	/**
	 * Rejects the value if its moment is after the current moment of the clock, reading its name and
	 * moment from the value itself.
	 *
	 * @throws FutureValueException if the moment is in the future
	 */
	public static void requireNotInFuture(Value<Instant> value, Clock clock) {
		if (value.value().isAfter(clock.instant())) {
			throw new FutureValueException(value.name(), value.value());
		}
	}

}

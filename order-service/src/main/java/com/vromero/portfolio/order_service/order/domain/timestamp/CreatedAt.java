package com.vromero.portfolio.order_service.order.domain.timestamp;

import java.time.Clock;
import java.time.Instant;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.time.InstantValue;
import com.vromero.portfolio.shared_kernel.domain.time.Instants;

/**
 * Moment an order was created.
 * <p>
 * Invariant: a non-null moment, truncated to microseconds (ADR-0040), that is not in the future.
 * The current moment is read from the given {@link Clock}, so it is checked by the factory methods
 * once the value is created.
 */
@ValueObjectName("createdAt")
public final class CreatedAt extends InstantValue {

	private CreatedAt(Instant value) {
		super(value);
	}

	/** The current moment of the clock. */
	public static CreatedAt now(Clock clock) {
		return new CreatedAt(clock.instant());
	}

	/** An existing moment, rejected if it is in the future. */
	public static CreatedAt of(Instant value, Clock clock) {
		CreatedAt createdAt = new CreatedAt(value);
		Instants.requireNotInFuture(createdAt, clock);
		return createdAt;
	}

	/**
	 * A moment rebuilt from persistence. It is not checked against the current moment: it was valid
	 * when it was stored.
	 */
	public static CreatedAt restore(Instant value) {
		return new CreatedAt(value);
	}

}

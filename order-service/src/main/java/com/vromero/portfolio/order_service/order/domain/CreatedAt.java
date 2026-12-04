package com.vromero.portfolio.order_service.order.domain;

import java.time.Clock;
import java.time.Instant;

import com.vromero.portfolio.shared_kernel.domain.Instants;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * Moment an order was created.
 * <p>
 * Invariant: a non-null moment that is not in the future. The current moment is read from the
 * given {@link Clock}, so it is checked by the factory methods once the value is created.
 */
@ValueObjectName("createdAt")
public final class CreatedAt extends Value<Instant> {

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

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
	}

}

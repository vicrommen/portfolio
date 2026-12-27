package com.vromero.portfolio.catalog_service.product.domain.timestamp;

import java.time.Clock;
import java.time.Instant;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.time.InstantValue;
import com.vromero.portfolio.shared_kernel.domain.time.Instants;

/**
 * Moment a product was created.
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

	/**
	 * An existing moment, rejected if it is in the future, or {@code null} if it is missing
	 * (ADR-0054).
	 */
	public static CreatedAt of(Instant value, Clock clock) {
		return ValueUtils.ofNullable(value, instant -> {
			CreatedAt createdAt = new CreatedAt(instant);
			Instants.requireNotInFuture(createdAt, clock);
			return createdAt;
		});
	}

	/**
	 * A moment rebuilt from persistence. It is not checked against the current moment: it was valid
	 * when it was stored (ADR-0055). Returns {@code null} if the moment is missing (ADR-0054).
	 */
	public static CreatedAt restore(Instant value) {
		return ValueUtils.ofNullable(value, CreatedAt::new);
	}

}

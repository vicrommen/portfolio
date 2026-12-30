package com.vromero.portfolio.inventory_service.stock.domain.timestamp;

import java.time.Clock;
import java.time.Instant;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.time.InstantValue;
import com.vromero.portfolio.shared_kernel.domain.time.Instants;

/**
 * Moment a stock was last updated.
 * <p>
 * Invariant: a non-null moment, truncated to microseconds (ADR-0040), that is not in the future.
 * The current moment is read from the given {@link Clock}, so it is checked by the factory methods
 * once the value is created.
 */
@ValueObjectName("updatedAt")
public final class UpdatedAt extends InstantValue {

	private UpdatedAt(Instant value) {
		super(value);
	}

	/** The current moment of the clock. */
	public static UpdatedAt now(Clock clock) {
		return new UpdatedAt(clock.instant());
	}

	/**
	 * An existing moment, rejected if it is in the future, or {@code null} if it is missing
	 * (ADR-0054).
	 */
	public static UpdatedAt of(Instant value, Clock clock) {
		return ValueUtils.ofNullable(value, instant -> {
			UpdatedAt updatedAt = new UpdatedAt(instant);
			Instants.requireNotInFuture(updatedAt, clock);
			return updatedAt;
		});
	}

	/** The moment of the creation of what caused the update, which was already checked. */
	public static UpdatedAt of(CreatedAt createdAt) {
		return new UpdatedAt(createdAt.value());
	}

	/**
	 * A moment rebuilt from persistence. It is not checked against the current moment: it was valid
	 * when it was stored (ADR-0055). Returns {@code null} if the moment is missing (ADR-0054).
	 */
	public static UpdatedAt restore(Instant value) {
		return ValueUtils.ofNullable(value, UpdatedAt::new);
	}

	/**
	 * Rejects this moment if it is before the creation of what was updated, which calls it whenever it
	 * holds both moments, so the rule and its message are defined only here.
	 */
	public void validateNotBefore(CreatedAt createdAt) {
		if (value().isBefore(createdAt.value())) {
			throw new UpdatedBeforeCreatedException(this, createdAt);
		}
	}

}

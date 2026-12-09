package com.vromero.portfolio.shared_kernel.domain.aggregate;

import java.util.Objects;
import java.util.Optional;

/**
 * Outcome of an operation of an aggregate: the resulting aggregate, which is a new instance since
 * aggregates are immutable, and the event that records the change, if there was one.
 * <p>
 * Operations are idempotent: when the aggregate is already in the requested state, they return it
 * {@link #unchanged(Aggregate) unchanged}, without an event, and callers neither save nor publish
 * anything.
 *
 * @param <T> type of the aggregate
 * @param <E> type of the events of the aggregate
 */
public record Result<T extends Aggregate<?>, E extends DomainEvent>(T value, Optional<E> event) {

	public Result {
		Objects.requireNonNull(value, "value must not be null");
		Objects.requireNonNull(event, "event must not be null");
	}

	/** The operation changed the aggregate: {@code value} is its new state and {@code event} records the change. */
	public static <T extends Aggregate<?>, E extends DomainEvent> Result<T, E> changed(T value, E event) {
		return new Result<>(value, Optional.of(Objects.requireNonNull(event, "event must not be null")));
	}

	/** The aggregate was already in the requested state: nothing changed and no event is emitted. */
	public static <T extends Aggregate<?>, E extends DomainEvent> Result<T, E> unchanged(T value) {
		return new Result<>(value, Optional.empty());
	}

	/** Whether the operation changed the aggregate, and therefore emitted an event. */
	public boolean changed() {
		return event.isPresent();
	}

}

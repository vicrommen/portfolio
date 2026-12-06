package com.vromero.portfolio.shared_kernel.domain;

/**
 * Version of an aggregate, used for optimistic locking (ADR-0036).
 * <p>
 * Invariant: a non-null, non-negative number. The {@link #initial() initial} version (0) means that
 * the aggregate has never been stored; the persistence adapters assign the following ones. The
 * domain carries the version without comparing or incrementing it.
 */
@ValueObjectName("version")
public final class Version extends Value<Long> {

	private static final long INITIAL = 0;

	private Version(Long value) {
		super(value);
	}

	/** Version of an aggregate that has never been stored. */
	public static Version initial() {
		return new Version(INITIAL);
	}

	/** An existing version, for example one read from persistence. */
	public static Version of(Long value) {
		return new Version(value);
	}

	/** Whether the aggregate has never been stored. */
	public boolean isInitial() {
		return value() == INITIAL;
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireNotNegative(this);
	}

}

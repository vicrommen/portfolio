package com.vromero.portfolio.shared_kernel.domain.aggregate;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Version of an aggregate, used for optimistic locking (ADR-0036).
 * <p>
 * Invariant: a non-null, non-negative number. Persistence assigns it when an aggregate is stored,
 * so an aggregate that has never been stored has no version. The domain carries the version without
 * comparing or incrementing it.
 */
@ValueObjectName("version")
public final class Version extends Value<Long> {

	private Version(Long value) {
		super(value);
	}

	/**
	 * An existing version, for example one read from persistence, or {@code null} if it is missing
	 * (ADR-0016): a new aggregate has no version.
	 */
	public static Version of(Long value) {
		return ValueUtils.ofNullable(value, Version::new);
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireNotNegative(this);
	}

}

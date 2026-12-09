package com.vromero.portfolio.shared_kernel.utils.mothers;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Creates versions and raw version values for tests, shared by the mothers of every aggregate.
 */
public final class VersionMother {

	private static final long STORED = 3;

	private VersionMother() {
	}

	/** Version of an aggregate that has been stored and changed a few times. */
	public static Version stored() {
		return Version.of(STORED);
	}

	/**
	 * Version that a client read before the aggregate was changed again, so it is older than
	 * {@link #stored()}.
	 */
	public static Version outdated() {
		return Version.of(STORED - 1);
	}

	public static long storedValue() {
		return STORED;
	}

	public static long negativeValue() {
		return -1;
	}

}

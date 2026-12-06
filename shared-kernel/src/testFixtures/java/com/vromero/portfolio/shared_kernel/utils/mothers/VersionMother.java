package com.vromero.portfolio.shared_kernel.utils.mothers;

import com.vromero.portfolio.shared_kernel.domain.Version;

/**
 * Creates versions and raw version values for tests, shared by the mothers of every aggregate.
 */
public final class VersionMother {

	private static final long STORED = 3;

	private VersionMother() {
	}

	/** Version of an aggregate that has never been stored. */
	public static Version initial() {
		return Version.initial();
	}

	/** Version of an aggregate that has been stored and changed a few times. */
	public static Version stored() {
		return Version.of(STORED);
	}

	public static long storedValue() {
		return STORED;
	}

	public static long negativeValue() {
		return -1;
	}

}

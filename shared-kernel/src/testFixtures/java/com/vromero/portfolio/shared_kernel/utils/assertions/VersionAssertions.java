package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Reusable assertions for {@link Version}. The expected messages are defined here once.
 */
public final class VersionAssertions {

	private static final String NAME = "version";

	private VersionAssertions() {
	}

	public static void assertEquals(Version expected, Version actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertCreatedFrom(long expectedValue, Version actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(NAME, creation);
	}

	public static void assertRejectedAsNegative(long value, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsNegative(NAME, value, creation);
	}


}

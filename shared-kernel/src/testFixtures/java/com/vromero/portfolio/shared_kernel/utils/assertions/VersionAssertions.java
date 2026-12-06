package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.Id;
import com.vromero.portfolio.shared_kernel.domain.Version;
import com.vromero.portfolio.shared_kernel.domain.VersionConflictException;

/**
 * Reusable assertions for {@link Version} and for the {@link VersionConflictException} raised by
 * write repositories. The expected messages are defined here once.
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

	public static void assertIsInitial(Version actual) {
		assertThat(actual.isInitial()).isTrue();
		assertThat(actual.value()).isZero();
	}

	public static void assertIsNotInitial(Version actual) {
		assertThat(actual.isInitial()).isFalse();
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(NAME, creation);
	}

	public static void assertRejectedAsNegative(long value, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsNegative(NAME, value, creation);
	}

	/** The operation fails because the aggregate with that id is not at its stored version. */
	public static void assertRejectedAsConflict(Id id, ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(VersionConflictException.class, exception -> {
					assertThat(exception.code()).isEqualTo(VersionConflictException.CODE);
					assertThat(exception.id()).isEqualTo(id);
				})
				.hasMessage(id.name() + " " + id + " is not at its stored version");
	}

}

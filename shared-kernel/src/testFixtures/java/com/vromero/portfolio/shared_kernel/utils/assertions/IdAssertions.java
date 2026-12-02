package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.Id;

/**
 * Reusable assertions for any {@link Id} subclass. The expected rejection messages are defined
 * here once, matching the validation in {@link Id}.
 */
public final class IdAssertions {

	private IdAssertions() {
	}

	public static <T extends Id> void assertEquals(T expected, T actual) {
		assertThat(actual).isEqualTo(expected);
		assertThat(actual).hasSameHashCodeAs(expected);
	}

	public static void assertNotEquals(Id unexpected, Id actual) {
		assertThat(actual).isNotEqualTo(unexpected);
	}

	public static void assertCreatedFrom(UUID expectedValue, Id actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
		assertThat(actual.toString()).isEqualTo(expectedValue.toString());
	}

	public static void assertCreatedFrom(String expectedValue, Id actual) {
		assertCreatedFrom(UUID.fromString(expectedValue), actual);
	}

	public static void assertIsVersion4(Id actual) {
		assertThat(actual.value().version()).isEqualTo(4);
	}

	public static void assertRejectedAsNull(Class<? extends Id> type, ThrowingCallable creation) {
		assertRejected(creation, type.getSimpleName() + " must not be null");
	}

	public static void assertRejectedAsMalformed(Class<? extends Id> type, String value, ThrowingCallable creation) {
		assertRejected(creation, type.getSimpleName() + " is not a valid UUID: " + value);
	}

	public static void assertRejectedAsNotVersion4(Class<? extends Id> type, UUID value, ThrowingCallable creation) {
		assertRejected(creation, type.getSimpleName() + " must be a version 4 UUID, but was version "
				+ value.version() + ": " + value);
	}

	private static void assertRejected(ThrowingCallable creation, String expectedMessage) {
		assertThatThrownBy(creation)
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage(expectedMessage);
	}

}

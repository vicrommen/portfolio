package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.id.Id;
import com.vromero.portfolio.shared_kernel.domain.id.InvalidUuidException;

/**
 * Reusable assertions for any {@link Id} subclass. The expected rejection messages are defined
 * here once, matching the validation in {@link Id}.
 */
public final class IdAssertions {

	private IdAssertions() {
	}

	public static <T extends Id> void assertEquals(T expected, T actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(Id unexpected, Id actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertCreatedFrom(UUID expectedValue, Id actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
		assertThat(actual.toString()).isEqualTo(expectedValue.toString());
	}

	public static void assertIsVersion4(Id actual) {
		assertThat(actual.value().version()).isEqualTo(4);
	}

	public static void assertRejectedAsNull(String name, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(name, creation);
	}

	public static void assertRejectedAsNotVersion4(String name, UUID value, ThrowingCallable creation) {
		assertRejected(creation, name + " must be a version 4 UUID, but was version "
				+ value.version() + ": " + value);
	}

	private static void assertRejected(ThrowingCallable creation, String expectedMessage) {
		assertThatThrownBy(creation)
				.isInstanceOfSatisfying(InvalidUuidException.class,
						exception -> assertThat(exception.code()).isEqualTo(InvalidUuidException.CODE))
				.hasMessage(expectedMessage);
	}

}

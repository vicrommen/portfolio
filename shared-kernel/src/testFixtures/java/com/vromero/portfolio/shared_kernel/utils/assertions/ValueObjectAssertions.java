package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

/**
 * Checks shared by every value object (ADR-0016): equality by value and rejection of invalid values
 * with {@link IllegalArgumentException}. Object-specific assertions classes delegate to it.
 */
public final class ValueObjectAssertions {

	private ValueObjectAssertions() {
	}

	public static <T> void assertEquals(T expected, T actual) {
		assertThat(actual).isEqualTo(expected);
		assertThat(actual).hasSameHashCodeAs(expected);
	}

	public static void assertNotEquals(Object unexpected, Object actual) {
		assertThat(actual).isNotEqualTo(unexpected);
	}

	public static void assertRejected(String expectedMessage, ThrowingCallable creation) {
		assertThatThrownBy(creation)
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage(expectedMessage);
	}

}

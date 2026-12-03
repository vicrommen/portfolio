package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Checks shared by every value object (ADR-0016): equality by value and rejection of invalid values
 * with an {@link InvalidValueException} of the expected type, code and message. Object-specific assertions classes delegate to it.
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

	public static void assertRejected(Class<? extends InvalidValueException> expectedType, String expectedCode,
			String expectedMessage, ThrowingCallable creation) {
		assertThatThrownBy(creation)
				.isInstanceOfSatisfying(expectedType, exception -> assertThat(exception.code()).isEqualTo(expectedCode))
				.hasMessage(expectedMessage);
	}

}

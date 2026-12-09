package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.function.Supplier;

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

	/**
	 * The factory returns {@code null} for a missing value: whether the value is mandatory is decided
	 * by its holder (ADR-0016).
	 */
	public static void assertNothingCreatedFromNull(Supplier<?> creation) {
		assertThat(creation.get()).isNull();
	}

	/**
	 * The creation is rejected with an exception of the expected type, which carries the expected code,
	 * the public name of the rejected value ({@code field}) and the expected message.
	 */
	public static void assertRejected(Class<? extends InvalidValueException> expectedType, String expectedCode,
			String expectedField, String expectedMessage, ThrowingCallable creation) {
		assertThatThrownBy(creation)
				.isInstanceOfSatisfying(expectedType, exception -> {
					assertThat(exception.code()).isEqualTo(expectedCode);
					assertThat(exception.field()).isEqualTo(expectedField);
				})
				.hasMessage(expectedMessage);
	}

}

package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.RequiredValueException;
import com.vromero.portfolio.shared_kernel.domain.Validations;

/**
 * Reusable assertions for the common validations of {@link Validations}. The expected messages are
 * defined here once, matching {@link Validations}.
 */
public final class ValidationsAssertions {

	private ValidationsAssertions() {
	}

	public static void assertRejectedAsNull(String field, ThrowingCallable creation) {
		assertRejected(field + " must not be null", creation);
	}

	private static void assertRejected(String expectedMessage, ThrowingCallable creation) {
		assertThatThrownBy(creation)
				.isInstanceOfSatisfying(RequiredValueException.class,
						exception -> assertThat(exception.code()).isEqualTo(RequiredValueException.CODE))
				.hasMessage(expectedMessage);
	}

}

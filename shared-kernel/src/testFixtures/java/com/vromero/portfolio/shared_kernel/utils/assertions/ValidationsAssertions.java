package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.Validations;

/**
 * Reusable assertions for the common validations of {@link Validations}. The expected messages are
 * defined here once, matching {@link Validations}.
 */
public final class ValidationsAssertions {

	private ValidationsAssertions() {
	}

	public static void assertRejectedAsNull(Class<?> type, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(type.getSimpleName() + " must not be null", creation);
	}

	public static void assertRejectedAsNull(Class<?> type, String field, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(type.getSimpleName() + " " + field + " must not be null", creation);
	}

}

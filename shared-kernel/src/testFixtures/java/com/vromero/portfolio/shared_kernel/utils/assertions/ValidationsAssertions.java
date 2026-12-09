package com.vromero.portfolio.shared_kernel.utils.assertions;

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
		ValueObjectAssertions.assertRejected(RequiredValueException.class, RequiredValueException.CODE, field,
				field + " must not be null", creation);
	}

}

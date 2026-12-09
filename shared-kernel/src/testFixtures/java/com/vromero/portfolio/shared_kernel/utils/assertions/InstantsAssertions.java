package com.vromero.portfolio.shared_kernel.utils.assertions;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.time.FutureValueException;
import com.vromero.portfolio.shared_kernel.domain.time.Instants;

/**
 * Reusable assertions for the validations of {@link Instants}. The expected messages are defined
 * here once, matching {@link FutureValueException}.
 */
public final class InstantsAssertions {

	private InstantsAssertions() {
	}

	public static void assertRejectedAsFuture(String name, Instant value, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(FutureValueException.class, FutureValueException.CODE, name,
				name + " must not be in the future: " + value, creation);
	}

}

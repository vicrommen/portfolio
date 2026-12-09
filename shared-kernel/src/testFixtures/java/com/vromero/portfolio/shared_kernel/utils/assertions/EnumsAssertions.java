package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.UnknownValueException;

/**
 * Reusable assertions for texts that must be one of a closed set of values, such as the constants
 * of an enum.
 */
public final class EnumsAssertions {

	private EnumsAssertions() {
	}

	/** {@code allowed} is written as the list prints it, for example {@code [ASC, DESC]}. */
	public static void assertRejectedAsUnknown(String name, String allowed, String text, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(UnknownValueException.class, UnknownValueException.CODE, name,
				name + " must be one of " + allowed + ", but was " + text, creation);
	}

}

package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.number.NegativeValueException;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;
import com.vromero.portfolio.shared_kernel.domain.number.ValueTooSmallException;
import com.vromero.portfolio.shared_kernel.domain.number.ZeroValueException;

/**
 * Reusable assertions for the validations of {@link Numbers}. The expected messages are defined
 * here once, matching its exceptions.
 */
public final class NumbersAssertions {

	private NumbersAssertions() {
	}

	public static void assertRejectedAsNegative(String name, Number value, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(NegativeValueException.class, NegativeValueException.CODE, name,
				name + " must not be negative: " + value, creation);
	}

	public static void assertRejectedAsTooSmall(String name, Number minimum, Number value,
			ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(ValueTooSmallException.class, ValueTooSmallException.CODE, name,
				name + " must be at least " + minimum + ", but was " + value, creation);
	}

	public static void assertRejectedAsZero(String name, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(ZeroValueException.class, ZeroValueException.CODE, name,
				name + " must not be zero", creation);
	}

}

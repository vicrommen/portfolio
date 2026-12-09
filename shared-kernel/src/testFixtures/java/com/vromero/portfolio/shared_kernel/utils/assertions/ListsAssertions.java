package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.list.EmptyValueException;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * Reusable assertions for the validations of {@link Lists}. The expected messages are defined here
 * once, matching its exceptions.
 */
public final class ListsAssertions {

	private ListsAssertions() {
	}

	public static void assertRejectedAsEmpty(String name, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(EmptyValueException.class, EmptyValueException.CODE, name,
				name + " must not be empty", creation);
	}

	public static void assertRejectedAsNullElement(String name, int index, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(name + "[" + index + "]", creation);
	}

}

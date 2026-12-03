package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.Text;
import com.vromero.portfolio.shared_kernel.domain.TextSize;

/**
 * Reusable assertions for the text validation of {@link Text}. The expected messages are defined
 * here once, matching {@link Text}.
 */
public final class TextAssertions {

	private TextAssertions() {
	}

	public static void assertRejectedAsBlank(Class<?> type, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(type.getSimpleName() + " must not be blank", creation);
	}

	public static void assertRejectedAsTooLong(Class<?> type, TextSize size, int actualLength,
			ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(type.getSimpleName() + " must have at most " + size.maxLength()
				+ " characters, but had " + actualLength, creation);
	}

	public static void assertRejectedAsMultiLine(Class<?> type, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(type.getSimpleName() + " must be a single line", creation);
	}

}

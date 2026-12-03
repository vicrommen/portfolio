package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.Text;
import com.vromero.portfolio.shared_kernel.domain.BlankValueException;
import com.vromero.portfolio.shared_kernel.domain.MultiLineValueException;
import com.vromero.portfolio.shared_kernel.domain.TextSize;
import com.vromero.portfolio.shared_kernel.domain.TooLongValueException;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectNames;

/**
 * Reusable assertions for the text validation of {@link Text}. The expected messages are defined
 * here once, matching {@link Text}.
 */
public final class TextAssertions {

	private TextAssertions() {
	}

	public static void assertRejectedAsBlank(Class<?> type, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(BlankValueException.class, BlankValueException.CODE,
				ValueObjectNames.of(type) + " must not be blank", creation);
	}

	public static void assertRejectedAsTooLong(Class<?> type, TextSize size, int actualLength,
			ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(TooLongValueException.class, TooLongValueException.CODE,
				ValueObjectNames.of(type) + " must have at most " + size.maxLength()
				+ " characters, but had " + actualLength, creation);
	}

	public static void assertRejectedAsMultiLine(Class<?> type, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(MultiLineValueException.class, MultiLineValueException.CODE,
				ValueObjectNames.of(type) + " must be a single line", creation);
	}

}

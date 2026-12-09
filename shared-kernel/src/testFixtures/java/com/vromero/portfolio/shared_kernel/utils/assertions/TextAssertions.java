package com.vromero.portfolio.shared_kernel.utils.assertions;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.text.BlankValueException;
import com.vromero.portfolio.shared_kernel.domain.text.MultiLineValueException;
import com.vromero.portfolio.shared_kernel.domain.text.Text;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.domain.text.TooLongValueException;

/**
 * Reusable assertions for the text validation of {@link Text}. The expected messages are defined
 * here once, matching {@link Text}.
 */
public final class TextAssertions {

	private TextAssertions() {
	}

	public static void assertRejectedAsBlank(String name, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(BlankValueException.class, BlankValueException.CODE, name,
				name + " must not be blank", creation);
	}

	public static void assertRejectedAsTooLong(String name, TextSize size, int actualLength,
			ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(TooLongValueException.class, TooLongValueException.CODE, name,
				name + " must have at most " + size.maxLength()
				+ " characters, but had " + actualLength, creation);
	}

	public static void assertRejectedAsMultiLine(String name, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(MultiLineValueException.class, MultiLineValueException.CODE, name,
				name + " must be a single line", creation);
	}

}

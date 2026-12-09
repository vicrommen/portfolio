package com.vromero.portfolio.shared_kernel.utils.mothers;

import com.vromero.portfolio.shared_kernel.domain.text.TextSize;

/**
 * Creates raw text inputs for tests of text value objects.
 */
public final class TextMother {

	private TextMother() {
	}

	public static String blank() {
		return "   ";
	}

	public static String withSurroundingSpaces(String value) {
		return "  " + value + " ";
	}

	public static String ofMaximumLength(TextSize size) {
		return "x".repeat(size.maxLength());
	}

	public static String tooLongFor(TextSize size) {
		return "x".repeat(size.maxLength() + 1);
	}

	public static String multiLine() {
		return "first line\nsecond line";
	}

}

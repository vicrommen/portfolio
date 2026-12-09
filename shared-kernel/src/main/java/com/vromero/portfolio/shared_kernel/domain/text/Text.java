package com.vromero.portfolio.shared_kernel.domain.text;

import java.util.regex.Pattern;

/**
 * Validation for text values, shared by the value objects of every microservice so that the same
 * rule always behaves and reads the same (ADR-0016, ADR-0025). Error messages are named after the
 * value object type, for example {@code "city must not be blank"}.
 */
public final class Text {

	private static final Pattern LINE_BREAK = Pattern.compile("\\R");

	private Text() {
	}

	/**
	 * Validates a text value object, reading its name, value and size from the value object itself:
	 * rejects it if it is null or blank, longer than the size allows, or has line breaks when the size
	 * is single-line.
	 */
	public static void require(TextValue textValue) {
		require(textValue.name(), textValue.value(), textValue.size());
	}

	private static String require(String name, String value, TextSize size) {
		if (value == null || value.isBlank()) {
			throw new BlankValueException(name);
		}
		String stripped = value.strip();
		if (stripped.length() > size.maxLength()) {
			throw new TooLongValueException(name, size.maxLength(), stripped.length());
		}
		if (!size.lineBreaksAllowed() && LINE_BREAK.matcher(stripped).find()) {
			throw new MultiLineValueException(name);
		}
		return stripped;
	}

}

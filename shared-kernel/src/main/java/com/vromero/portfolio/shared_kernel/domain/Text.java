package com.vromero.portfolio.shared_kernel.domain;

import java.util.regex.Pattern;

/**
 * Validation for text values, shared by the value objects of every microservice so that the same
 * rule always behaves and reads the same (ADR-0016, ADR-0025). Error messages are named after the
 * value object type, for example {@code "City must not be blank"}.
 */
public final class Text {

	private static final Pattern LINE_BREAK = Pattern.compile("\\R");

	private Text() {
	}

	/**
	 * Returns the value without surrounding whitespace, rejecting it if it is null or blank, longer
	 * than the size allows, or has line breaks when the size is single-line.
	 */
	public static String require(Class<?> type, String value, TextSize size) {
		String name = ValueObjectNames.of(type);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(name + " must not be blank");
		}
		String stripped = value.strip();
		if (stripped.length() > size.maxLength()) {
			throw new IllegalArgumentException(name + " must have at most " + size.maxLength()
					+ " characters, but had " + stripped.length());
		}
		if (!size.lineBreaksAllowed() && LINE_BREAK.matcher(stripped).find()) {
			throw new IllegalArgumentException(name + " must be a single line");
		}
		return stripped;
	}

}

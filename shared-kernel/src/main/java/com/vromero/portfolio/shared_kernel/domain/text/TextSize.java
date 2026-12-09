package com.vromero.portfolio.shared_kernel.domain.text;

/**
 * Standard sizes for text values across the platform (ADR-0025). Every value object that holds a
 * string declares one of them, so lengths are consistent everywhere (validation, database columns,
 * API contracts) and change in a single place.
 */
public enum TextSize {

	/** Short single-line values, such as names, cities or regions. */
	SHORT(100, false),

	/** Medium single-line values, such as address lines or titles. */
	MEDIUM(255, false),

	/** Long values that may span several lines, such as descriptions or comments. */
	LONG(2000, true);

	private final int maxLength;
	private final boolean lineBreaksAllowed;

	TextSize(int maxLength, boolean lineBreaksAllowed) {
		this.maxLength = maxLength;
		this.lineBreaksAllowed = lineBreaksAllowed;
	}

	public int maxLength() {
		return maxLength;
	}

	public boolean lineBreaksAllowed() {
		return lineBreaksAllowed;
	}

}

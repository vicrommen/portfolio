package com.vromero.portfolio.catalog_service.utils.mothers.product;

import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link Description} instances and description inputs for tests.
 */
public final class DescriptionMother {

	private DescriptionMother() {
	}

	public static Description random() {
		return Description.of(validValue());
	}

	/** Other than {@link #random()}. */
	public static Description other() {
		return Description.of("Running shoes with extra grip for mountain trails");
	}

	public static Description withValue(String value) {
		return Description.of(value);
	}

	public static String validValue() {
		return "Light running shoes for road and track";
	}

	public static String validValueWithSurroundingSpaces() {
		return TextMother.withSurroundingSpaces(validValue());
	}

	public static String blankValue() {
		return TextMother.blank();
	}

	public static String valueOfMaximumLength() {
		return TextMother.ofMaximumLength(TextSize.LONG);
	}

	public static String tooLongValue() {
		return TextMother.tooLongFor(TextSize.LONG);
	}

	public static String multiLineValue() {
		return TextMother.multiLine();
	}

}

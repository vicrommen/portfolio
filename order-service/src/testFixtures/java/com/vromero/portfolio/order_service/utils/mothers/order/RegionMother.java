package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link Region} instances and region inputs for tests.
 */
public final class RegionMother {

	private RegionMother() {
	}

	public static Region random() {
		return Region.of(validValue());
	}

	public static String validValue() {
		return "Madrid";
	}

	public static String validValueWithSurroundingSpaces() {
		return TextMother.withSurroundingSpaces(validValue());
	}

	public static String blankValue() {
		return TextMother.blank();
	}

	public static String valueOfMaximumLength() {
		return TextMother.ofMaximumLength(TextSize.SHORT);
	}

	public static String tooLongValue() {
		return TextMother.tooLongFor(TextSize.SHORT);
	}

	public static String multiLineValue() {
		return TextMother.multiLine();
	}

}

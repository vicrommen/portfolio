package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.City;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link City} instances and city inputs for tests.
 */
public final class CityMother {

	private CityMother() {
	}

	public static City random() {
		return City.of(validValue());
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

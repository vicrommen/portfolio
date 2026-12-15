package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link AddressLine2} instances and second address line inputs for tests.
 */
public final class AddressLine2Mother {

	private AddressLine2Mother() {
	}

	public static AddressLine2 random() {
		return AddressLine2.of(validValue());
	}

	public static String validValue() {
		return "3rd floor, door B";
	}

	public static String validValueWithSurroundingSpaces() {
		return TextMother.withSurroundingSpaces(validValue());
	}

	public static String blankValue() {
		return TextMother.blank();
	}

	public static String valueOfMaximumLength() {
		return TextMother.ofMaximumLength(TextSize.MEDIUM);
	}

	public static String tooLongValue() {
		return TextMother.tooLongFor(TextSize.MEDIUM);
	}

	public static String multiLineValue() {
		return TextMother.multiLine();
	}

}

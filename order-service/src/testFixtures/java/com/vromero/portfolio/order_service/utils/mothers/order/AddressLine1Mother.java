package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.AddressLine1;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link AddressLine1} instances and first address line inputs for tests.
 */
public final class AddressLine1Mother {

	private AddressLine1Mother() {
	}

	public static AddressLine1 random() {
		return AddressLine1.of(validValue());
	}

	public static String validValue() {
		return "Calle de Alcala 42";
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

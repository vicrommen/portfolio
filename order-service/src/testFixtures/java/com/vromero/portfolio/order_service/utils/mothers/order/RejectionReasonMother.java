package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link RejectionReason} instances and rejection reason inputs for tests.
 */
public final class RejectionReasonMother {

	private RejectionReasonMother() {
	}

	public static RejectionReason random() {
		return RejectionReason.of(validValue());
	}

	public static String validValue() {
		return "A product is out of stock";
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

	/** A reason other than the one of {@link #random()}. */
	public static RejectionReason other() {
		return RejectionReason.of("The payment was declined");
	}

}

package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link CancellationReason} instances and cancellation reason inputs for tests.
 */
public final class CancellationReasonMother {

	private CancellationReasonMother() {
	}

	public static CancellationReason random() {
		return CancellationReason.of(validValue());
	}

	public static String validValue() {
		return "I ordered the wrong size";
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
	public static CancellationReason other() {
		return CancellationReason.of("I found it cheaper");
	}

}

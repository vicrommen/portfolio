package com.vromero.portfolio.order_service.order.domain.status;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.LongText;

/**
 * Reason given for cancelling an order. It may span several lines.
 */
@ValueObjectName("cancellationReason")
public final class CancellationReason extends LongText {

	private CancellationReason(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static CancellationReason of(String value) {
		return ValueUtils.ofNullable(value, CancellationReason::new);
	}

}

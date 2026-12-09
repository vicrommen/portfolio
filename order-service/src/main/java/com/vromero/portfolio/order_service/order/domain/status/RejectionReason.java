package com.vromero.portfolio.order_service.order.domain.status;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.LongText;

/**
 * Reason why an order was rejected (for example, a product out of stock). It may span several lines.
 */
@ValueObjectName("rejectionReason")
public final class RejectionReason extends LongText {

	private RejectionReason(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static RejectionReason of(String value) {
		return ValueUtils.ofNullable(value, RejectionReason::new);
	}

}

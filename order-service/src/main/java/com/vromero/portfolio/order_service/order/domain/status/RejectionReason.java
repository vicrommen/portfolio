package com.vromero.portfolio.order_service.order.domain.status;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.text.LongText;

/**
 * Reason why an order was rejected (for example, a product out of stock). It may span several lines.
 */
@ValueObjectName("rejectionReason")
public final class RejectionReason extends LongText {

	private RejectionReason(String value) {
		super(value);
	}

	public static RejectionReason of(String value) {
		return new RejectionReason(value);
	}

}

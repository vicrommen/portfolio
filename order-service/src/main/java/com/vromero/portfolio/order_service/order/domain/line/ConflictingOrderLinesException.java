package com.vromero.portfolio.order_service.order.domain.line;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when two lines of the same product cannot be merged because their product name or unit
 * price differ.
 */
public class ConflictingOrderLinesException extends InvalidValueException {

	public static final String CODE = "value.conflicting-lines";

	public ConflictingOrderLinesException(OrderLine line, OrderLine other) {
		super(CODE, "lines of product " + line.productId() + " must have the same productName and unitPrice to be merged: "
				+ line.productName() + " at " + line.unitPrice() + " and " + other.productName() + " at "
				+ other.unitPrice());
	}

}

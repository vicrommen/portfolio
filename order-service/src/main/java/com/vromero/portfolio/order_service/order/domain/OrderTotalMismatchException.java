package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.order_service.order.domain.line.Total;
import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when the total of an order is not the total of its lines.
 */
public class OrderTotalMismatchException extends InvalidValueException {

	public static final String CODE = "value.total-mismatch";

	public OrderTotalMismatchException(Total expected, Total actual) {
		super(CODE, actual.name(), actual.name() + " must be the total of the lines, " + expected + ", but was " + actual);
	}

}

package com.vromero.portfolio.order_service.order.domain.line;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when an order is placed with more different products than allowed. Its message tells the customer
 * how to go on.
 */
public class TooManyProductsException extends InvalidValueException {

	public static final String CODE = "value.too-many-products";

	public TooManyProductsException(int maximum, int products) {
		super(CODE, OrderLines.NAME, "must have at most " + maximum + " different products, but had " + products
				+ ": remove some of them, or split the order into several");
	}

}

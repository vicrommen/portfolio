package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.NotFoundException;

/**
 * Raised when an operation refers to an order that does not exist.
 */
public class OrderNotFoundException extends NotFoundException {

	public static final String CODE = "order.not-found";

	public OrderNotFoundException(OrderId id) {
		super(CODE, "order " + id + " does not exist");
	}

}

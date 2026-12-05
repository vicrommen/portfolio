package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation is not allowed in the current status of an order. There is a factory
 * method per operation.
 */
public class OrderStatusNotAllowedException extends BusinessRuleViolationException {

	public static final String CODE = "order.status-not-allowed";

	private OrderStatusNotAllowedException(String message) {
		super(CODE, message);
	}

	/** The shipping address cannot be changed in the status of the order. */
	public static OrderStatusNotAllowedException toChangeShippingAddress(OrderStatus status) {
		return new OrderStatusNotAllowedException("shippingAddress cannot be changed in status " + status);
	}

	/**
	 * The cancellation cannot be requested in the status of the order: it is not pending nor confirmed,
	 * or its cancellation was already requested with another reason.
	 */
	public static OrderStatusNotAllowedException toRequestCancellation(OrderStatus status) {
		return new OrderStatusNotAllowedException("cancellation cannot be requested in status " + status);
	}

	/** The order cannot be cancelled in its status: its cancellation has not been requested. */
	public static OrderStatusNotAllowedException toCancel(OrderStatus status) {
		return new OrderStatusNotAllowedException("order cannot be cancelled in status " + status);
	}

}

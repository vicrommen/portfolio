package com.vromero.portfolio.order_service.order.domain.status;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation is not allowed in the current status of an order. There is a factory
 * method per operation. Carries that status, so that callers can tell the cases apart without
 * reading the message.
 */
public class OrderStatusNotAllowedException extends BusinessRuleViolationException {

	public static final String CODE = "order.status-not-allowed";

	private final OrderStatus status;

	private OrderStatusNotAllowedException(OrderStatus status, String message) {
		super(CODE, message);
		this.status = status;
	}

	/** The status of the order, which does not allow the operation. */
	public OrderStatus status() {
		return status;
	}

	/** The shipping address cannot be changed in the status of the order. */
	public static OrderStatusNotAllowedException toChangeShippingAddress(OrderStatus status) {
		return new OrderStatusNotAllowedException(status, "shippingAddress cannot be changed in status " + status);
	}

	/** The order cannot be confirmed in its status: it is no longer pending. */
	public static OrderStatusNotAllowedException toConfirm(OrderStatus status) {
		return new OrderStatusNotAllowedException(status, "order cannot be confirmed in status " + status);
	}

	/**
	 * The order cannot be rejected in its status: it is no longer pending, or it was already rejected
	 * with another reason.
	 */
	public static OrderStatusNotAllowedException toReject(OrderStatus status) {
		return new OrderStatusNotAllowedException(status, "order cannot be rejected in status " + status);
	}

	/**
	 * The cancellation cannot be requested in the status of the order: it is not pending nor confirmed,
	 * or its cancellation was already requested with another reason.
	 */
	public static OrderStatusNotAllowedException toRequestCancellation(OrderStatus status) {
		return new OrderStatusNotAllowedException(status, "cancellation cannot be requested in status " + status);
	}

	/** The order cannot be cancelled in its status: its cancellation has not been requested. */
	public static OrderStatusNotAllowedException toCancel(OrderStatus status) {
		return new OrderStatusNotAllowedException(status, "order cannot be cancelled in status " + status);
	}

}

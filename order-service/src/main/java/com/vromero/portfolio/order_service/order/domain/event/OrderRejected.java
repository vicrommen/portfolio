package com.vromero.portfolio.order_service.order.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;

/**
 * An order was rejected: the steps that process it did not accept it (for example, a product was
 * out of stock), so it does not go ahead. Carries the reason.
 */
public record OrderRejected(OrderId orderId, RejectionReason rejectionReason, Instant occurredAt)
		implements OrderEvent {

	public OrderRejected {
		Objects.requireNonNull(orderId, "orderId must not be null");
		Objects.requireNonNull(rejectionReason, "rejectionReason must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given order having been rejected, when it was last updated. */
	public static OrderRejected of(Order order) {
		return new OrderRejected(order.id(), order.rejectionReason(), order.updatedAt().value());
	}

}

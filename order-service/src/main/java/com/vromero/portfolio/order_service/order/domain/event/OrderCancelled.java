package com.vromero.portfolio.order_service.order.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;

/**
 * An order was cancelled: the steps that process it undid what was done for it after its
 * cancellation was requested. Carries the reason given when the cancellation was requested.
 */
public record OrderCancelled(OrderId orderId, CancellationReason cancellationReason, Instant occurredAt)
		implements OrderEvent {

	public OrderCancelled {
		Objects.requireNonNull(orderId, "orderId must not be null");
		Objects.requireNonNull(cancellationReason, "cancellationReason must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given order having been cancelled, when it was last updated. */
	public static OrderCancelled of(Order order) {
		return new OrderCancelled(order.id(), order.cancellationReason(), order.updatedAt().value());
	}

}

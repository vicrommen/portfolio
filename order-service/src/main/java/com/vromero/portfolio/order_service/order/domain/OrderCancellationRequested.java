package com.vromero.portfolio.order_service.order.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * The customer requested the cancellation of an order. The steps that process the order undo what
 * was done for it (for example, returning the stock and refunding the customer) before the order is
 * cancelled.
 */
public record OrderCancellationRequested(OrderId orderId, CancellationReason cancellationReason, Instant occurredAt)
		implements OrderEvent {

	public OrderCancellationRequested {
		Objects.requireNonNull(orderId, "orderId must not be null");
		Objects.requireNonNull(cancellationReason, "cancellationReason must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the cancellation of the given order having been requested, when it was last updated. */
	static OrderCancellationRequested of(Order order) {
		return new OrderCancellationRequested(order.id(), order.cancellationReason(), order.updatedAt().value());
	}

}

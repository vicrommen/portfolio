package com.vromero.portfolio.order_service.order.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * An order was confirmed: the steps that process it accepted it (for example, its stock was
 * reserved), so it goes ahead.
 */
public record OrderConfirmed(OrderId orderId, Instant occurredAt) implements OrderEvent {

	public OrderConfirmed {
		Objects.requireNonNull(orderId, "orderId must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given order having been confirmed, when it was last updated. */
	static OrderConfirmed of(Order order) {
		return new OrderConfirmed(order.id(), order.updatedAt().value());
	}

}

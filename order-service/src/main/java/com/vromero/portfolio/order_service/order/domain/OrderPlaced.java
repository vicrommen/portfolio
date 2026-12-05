package com.vromero.portfolio.order_service.order.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A customer placed a new order. It carries the data that the steps that process the order need
 * (for example, reserving stock and charging the customer), so they do not have to query the order.
 */
public record OrderPlaced(OrderId orderId, CustomerId customerId, OrderLines lines, Total total,
		Address shippingAddress, Instant occurredAt) implements OrderEvent {

	public OrderPlaced {
		Objects.requireNonNull(orderId, "orderId must not be null");
		Objects.requireNonNull(customerId, "customerId must not be null");
		Objects.requireNonNull(lines, "lines must not be null");
		Objects.requireNonNull(total, "total must not be null");
		Objects.requireNonNull(shippingAddress, "shippingAddress must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given order having been placed, which happened when it was last updated. */
	static OrderPlaced of(Order order) {
		return new OrderPlaced(order.id(), order.customerId(), order.lines(), order.total(), order.shippingAddress(),
				order.updatedAt().value());
	}

}

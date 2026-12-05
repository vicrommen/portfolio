package com.vromero.portfolio.order_service.order.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * The shipping address of an order was changed. It carries the new address only.
 */
public record ShippingAddressChanged(OrderId orderId, Address shippingAddress, Instant occurredAt)
		implements OrderEvent {

	public ShippingAddressChanged {
		Objects.requireNonNull(orderId, "orderId must not be null");
		Objects.requireNonNull(shippingAddress, "shippingAddress must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the shipping address of the given order having changed, when it was last updated. */
	static ShippingAddressChanged of(Order order) {
		return new ShippingAddressChanged(order.id(), order.shippingAddress(), order.updatedAt().value());
	}

}

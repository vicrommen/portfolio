package com.vromero.portfolio.order_service.order.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.address.Address;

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
	public static ShippingAddressChanged of(Order order) {
		return new ShippingAddressChanged(order.id(), order.shippingAddress(), order.updatedAt().value());
	}

}

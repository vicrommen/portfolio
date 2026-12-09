package com.vromero.portfolio.order_service.order.domain.event;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Event emitted by the {@link Order} aggregate. Each event is a record with its own data; the
 * interface is sealed, so a {@code switch} over the events of an order is exhaustive.
 */
public sealed interface OrderEvent extends DomainEvent
		permits OrderPlaced, ShippingAddressChanged, OrderConfirmed, OrderRejected, OrderCancellationRequested, OrderCancelled {

	/** The order the event is about. */
	OrderId orderId();

}

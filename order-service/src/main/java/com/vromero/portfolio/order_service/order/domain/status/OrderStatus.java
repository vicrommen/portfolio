package com.vromero.portfolio.order_service.order.domain.status;

/**
 * Status of an order in its lifecycle. It is a closed set: an order cannot be in a status that is
 * not listed here.
 */
public enum OrderStatus {

	PENDING,
	CONFIRMED,
	REJECTED,
	CANCELLATION_REQUESTED,
	CANCELLED

}

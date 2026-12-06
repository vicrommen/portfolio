package com.vromero.portfolio.order_service.order.domain;

import java.util.Optional;

/**
 * Read port for {@link Order} aggregates (ADR-0035). Implemented in infrastructure. Writes go
 * through {@link OrderRepository}.
 */
public interface OrderQueryRepository {

	/**
	 * The order with that id, rebuilt from persistence with its stored version and without events, or
	 * empty if it is not stored.
	 */
	Optional<Order> findById(OrderId id);

}

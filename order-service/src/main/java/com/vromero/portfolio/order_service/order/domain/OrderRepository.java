package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.VersionConflictException;

/**
 * Write port for {@link Order} aggregates (ADR-0035). Implemented in infrastructure. Reads go
 * through {@link OrderQueryRepository}.
 */
public interface OrderRepository {

	/**
	 * Stores the order and returns it as stored, with its new version (ADR-0036). An order at the
	 * initial version is stored as a new one; any other order replaces the stored one.
	 *
	 * @throws VersionConflictException if the order is not at its stored version: another operation
	 * changed it since it was loaded, an order with the same id is already stored while this one is at
	 * the initial version, or it is not stored while this one is not at the initial version
	 */
	Order save(Order order);

}

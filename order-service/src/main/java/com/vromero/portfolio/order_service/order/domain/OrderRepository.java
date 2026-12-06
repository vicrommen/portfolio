package com.vromero.portfolio.order_service.order.domain;

/**
 * Write port for {@link Order} aggregates (ADR-0035). Implemented in infrastructure. Reads go
 * through {@link OrderQueryRepository}.
 */
public interface OrderRepository {

	/**
	 * Stores the order and returns it as stored, with its new version (ADR-0036). An order without a
	 * version is stored as a new one; any other order replaces the stored one.
	 * <p>
	 * If the order is not at its stored version (another operation changed it since it was loaded, an
	 * order with the same id is already stored while this one has no version, or it is not stored while
	 * this one has a version), it fails with the exception of the persistence technology, which the
	 * API translates into a conflict.
	 */
	Order save(Order order);

}

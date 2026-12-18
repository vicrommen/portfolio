package com.vromero.portfolio.order_service.order.domain;

import java.util.Optional;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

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

	/**
	 * The page of orders that meet every filter of the criteria, sorted by its sorts and then by id
	 * (ADR-0039). Each order is rebuilt with its stored version and without events. The criteria has
	 * already been accepted by the white list of its search (ADR-0062), so its fields are searchable
	 * and its values valid; they are named as the parts of the order ({@code customerId},
	 * {@code status}, {@code createdAt}).
	 */
	Page<Order> search(ValidatedCriteria criteria);

}

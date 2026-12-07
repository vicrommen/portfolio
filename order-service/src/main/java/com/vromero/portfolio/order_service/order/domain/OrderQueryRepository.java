package com.vromero.portfolio.order_service.order.domain;

import java.util.Optional;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;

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
	 * (ADR-0039). Each order is rebuilt with its stored version and without events. The searchable
	 * fields are:
	 * <ul>
	 * <li>{@code customerId}: {@code EQ}, {@code IN}.</li>
	 * <li>{@code status}: {@code EQ}, {@code NE}, {@code IN}, {@code NIN}.</li>
	 * <li>{@code createdAt}: {@code GT}, {@code GTE}, {@code LT}, {@code LTE}, {@code BETWEEN}; sortable.</li>
	 * </ul>
	 *
	 * @throws InvalidValueException if a filter or sort is not on a searchable field, or a value is
	 *         not valid for its field
	 */
	Page<Order> search(Criteria criteria);

}

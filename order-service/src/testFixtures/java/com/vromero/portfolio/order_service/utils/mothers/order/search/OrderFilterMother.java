package com.vromero.portfolio.order_service.utils.mothers.order.search;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * Creates filters of order searches for tests, with their values as text, as clients send them.
 */
public final class OrderFilterMother {

	private OrderFilterMother() {
	}

	/** The orders of the customer. */
	public static Filter byCustomer(CustomerId customerId) {
		return byCustomerId(FilterOperator.EQ, customerId.value());
	}

	/** The customer id compared with the given UUID, valid or not, with the given operator. */
	public static Filter byCustomerId(FilterOperator operator, UUID customerId) {
		return Filter.of("customerId", operator, customerId.toString());
	}

	/** The status compared with the given statuses, with the given operator. */
	public static Filter byStatuses(FilterOperator operator, List<OrderStatus> statuses) {
		return Filter.of("status", operator, statuses.stream().map(OrderStatus::name).toList());
	}

	/** The creation moment compared with the given instants, with the given operator. */
	public static Filter byCreationMoments(FilterOperator operator, List<Instant> moments) {
		return Filter.of("createdAt", operator, moments.stream().map(Instant::toString).toList());
	}

	/** A filter on a part of the order that cannot be searched. */
	public static Filter byNonSearchableField() {
		return Filter.of(nonSearchableField(), FilterOperator.EQ, "Main Street");
	}

	public static String nonSearchableField() {
		return "shippingAddress";
	}

}

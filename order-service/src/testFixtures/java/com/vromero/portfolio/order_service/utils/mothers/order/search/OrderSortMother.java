package com.vromero.portfolio.order_service.utils.mothers.order.search;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Creates sorts of order searches for tests.
 */
public final class OrderSortMother {

	private OrderSortMother() {
	}

	/** The most recently created orders first. */
	public static Sort newestFirst() {
		return Sort.of("createdAt", SortDirection.DESC);
	}

	/** By status, which cannot be sorted by. */
	public static Sort byStatus() {
		return Sort.of("status", SortDirection.ASC);
	}

}

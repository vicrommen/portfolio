package com.vromero.portfolio.inventory_service.utils.mothers.stock.search;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Creates sorts of movement searches for tests.
 */
public final class StockMovementSortMother {

	private StockMovementSortMother() {
	}

	/** The most recent movements first. */
	public static Sort newestFirst() {
		return Sort.of("createdAt", SortDirection.DESC);
	}

}

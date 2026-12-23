package com.vromero.portfolio.inventory_service.utils.mothers.stock.search;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Creates sorts of stock searches for tests.
 */
public final class StockSortMother {

	private StockSortMother() {
	}

	/** The stocks with fewer units first. */
	public static Sort fewestUnitsFirst() {
		return Sort.of("quantity", SortDirection.ASC);
	}

}

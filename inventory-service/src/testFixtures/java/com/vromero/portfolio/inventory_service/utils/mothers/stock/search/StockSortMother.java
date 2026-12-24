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

	/** By product name, in alphabetical order. */
	public static Sort byProductName() {
		return Sort.of("productName", SortDirection.ASC);
	}

	/** The most recently created stocks first. */
	public static Sort newestFirst() {
		return Sort.of("createdAt", SortDirection.DESC);
	}

	/** The most recently updated stocks first. */
	public static Sort lastUpdatedFirst() {
		return Sort.of("updatedAt", SortDirection.DESC);
	}

	/** By product id, which cannot be sorted by. */
	public static Sort byProductId() {
		return Sort.of("productId", SortDirection.ASC);
	}

}

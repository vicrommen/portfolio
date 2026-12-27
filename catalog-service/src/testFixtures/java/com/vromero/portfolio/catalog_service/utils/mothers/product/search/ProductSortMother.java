package com.vromero.portfolio.catalog_service.utils.mothers.product.search;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Creates sorts of product searches for tests.
 */
public final class ProductSortMother {

	private ProductSortMother() {
	}

	/** By name, in alphabetical order. */
	public static Sort byName() {
		return Sort.of("name", SortDirection.ASC);
	}

	/** By the amount of the price, the lowest first. */
	public static Sort cheapestFirst() {
		return Sort.of("priceAmount", SortDirection.ASC);
	}

}

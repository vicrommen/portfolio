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

	/** The most recently created products first. */
	public static Sort newestFirst() {
		return Sort.of("createdAt", SortDirection.DESC);
	}

	/** The most recently updated products first. */
	public static Sort lastUpdatedFirst() {
		return Sort.of("updatedAt", SortDirection.DESC);
	}

	/** By id, which cannot be sorted by. */
	public static Sort byId() {
		return Sort.of("id", SortDirection.ASC);
	}

	/** By description, which cannot be sorted by. */
	public static Sort byDescription() {
		return Sort.of("description", SortDirection.ASC);
	}

	/** By the currency of the price, which cannot be sorted by. */
	public static Sort byPriceCurrency() {
		return Sort.of("priceCurrency", SortDirection.ASC);
	}

	/** By status, which cannot be sorted by. */
	public static Sort byStatus() {
		return Sort.of("status", SortDirection.ASC);
	}

}

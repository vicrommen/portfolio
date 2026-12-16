package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;

/**
 * Creates pages of the results of a search for tests, for example the page that a search is expected
 * to answer.
 */
public final class PageMother {

	private PageMother() {
	}

	/** The first page of the given size, holding every item that the search found, in the given order. */
	@SafeVarargs
	public static <T> Page<T> firstWithAll(int size, T... items) {
		return withItems(0, size, items.length, items);
	}

	/**
	 * The page of the given number and size, holding the given items in their order, of a search that
	 * found the given total of items.
	 */
	@SafeVarargs
	public static <T> Page<T> withItems(int page, int size, long totalItems, T... items) {
		return Page.of(List.of(items), page, size, totalItems);
	}

}

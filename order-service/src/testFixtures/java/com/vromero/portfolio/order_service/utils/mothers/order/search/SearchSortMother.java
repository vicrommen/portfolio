package com.vromero.portfolio.order_service.utils.mothers.order.search;

import com.vromero.portfolio.order_service.order.application.search.SearchSort;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;

public final class SearchSortMother {

	private SearchSortMother() {
	}

	public static SearchSort random() {
		return from(SortMother.newestFirst());
	}

	/** The text of the given sort, as a caller of the use case sends it. */
	public static SearchSort from(Sort sort) {
		return new SearchSort(sort.field(), sort.direction().name());
	}

	/** A sort with the given text as its direction. */
	public static SearchSort withDirection(String direction) {
		return new SearchSort(random().field(), direction);
	}

}

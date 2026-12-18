package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;

/**
 * Creates search criteria and their raw parts for tests.
 */
public final class CriteriaMother {

	private static final int SIZE = 20;

	private CriteriaMother() {
	}

	/** The first page of a search with a filter and a sort. */
	public static Criteria firstPage() {
		return Criteria.of(List.of(FilterMother.equalTo()), List.of(SortMother.newestFirst()), 0, SIZE);
	}

	/** The first page of a search without filters nor sorts. */
	public static Criteria withoutFiltersNorSorts() {
		return Criteria.of(List.of(), List.of(), 0, SIZE);
	}

	/** The first page of a search with the given filters and no sorts. */
	public static Criteria withFilters(Filter... filters) {
		return Criteria.of(List.of(filters), List.of(), 0, SIZE);
	}

	/** The first page of a search with the given sorts and no filters. */
	public static Criteria withSorts(Sort... sorts) {
		return Criteria.of(List.of(), List.of(sorts), 0, SIZE);
	}

	/** The given page of a search without filters nor sorts. */
	public static Criteria page(int page) {
		return Criteria.of(List.of(), List.of(), page, SIZE);
	}

	/** The given page, of the given size, of a search with the given filters and sorts. */
	public static Criteria page(int page, int size, List<Filter> filters, List<Sort> sorts) {
		return Criteria.of(filters, sorts, page, size);
	}

	public static int size() {
		return SIZE;
	}

	public static int minimumSize() {
		return 1;
	}

	public static int maximumSize() {
		return 100;
	}

}

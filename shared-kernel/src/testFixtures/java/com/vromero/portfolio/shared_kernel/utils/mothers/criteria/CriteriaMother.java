package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;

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

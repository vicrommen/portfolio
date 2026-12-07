package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Creates sorts and their raw parts for tests.
 */
public final class SortMother {

	private SortMother() {
	}

	/** Newest first. */
	public static Sort newestFirst() {
		return Sort.of(field(), SortDirection.DESC);
	}

	public static String field() {
		return "createdAt";
	}

}

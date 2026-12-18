package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Creates sorts and their raw parts for tests. Their fields match the white list of
 * {@link SearchableFieldsMother}.
 */
public final class SortMother {

	private SortMother() {
	}

	/** Newest first. */
	public static Sort newestFirst() {
		return Sort.of(field(), SortDirection.DESC);
	}

	/** A sort on a field that is not in the white list. */
	public static Sort onUnknownField() {
		return Sort.of(FilterMother.unknownField(), SortDirection.ASC);
	}

	/** A sort on a field of the white list that cannot be sorted by. */
	public static Sort onFieldThatIsNotSortable() {
		return Sort.of(FilterMother.field(), SortDirection.ASC);
	}

	public static String field() {
		return "createdAt";
	}

}

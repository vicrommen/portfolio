package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

/**
 * Creates validated criteria for tests. They can only be obtained by validating a {@link Criteria}
 * against a white list, so they are created that way: the criteria of {@link CriteriaMother},
 * accepted by the white list of {@link SearchableFieldsMother} unless another one is given.
 */
public final class ValidatedCriteriaMother {

	private ValidatedCriteriaMother() {
	}

	/** The first page of a search with a filter and a sort. */
	public static ValidatedCriteria firstPage() {
		return accepted(CriteriaMother.firstPage());
	}

	/** The first page of a search without filters nor sorts. */
	public static ValidatedCriteria withoutFiltersNorSorts() {
		return accepted(CriteriaMother.withoutFiltersNorSorts());
	}

	/** The first page of a search with the given filters and no sorts. */
	public static ValidatedCriteria withFilters(Filter... filters) {
		return accepted(CriteriaMother.withFilters(filters));
	}

	/** The first page of a search with the given sorts and no filters. */
	public static ValidatedCriteria withSorts(Sort... sorts) {
		return accepted(CriteriaMother.withSorts(sorts));
	}

	/** The given page of a search without filters nor sorts. */
	public static ValidatedCriteria page(int page) {
		return accepted(CriteriaMother.page(page));
	}

	/** The first page of a search with the given filters, accepted by the given white list. */
	public static ValidatedCriteria acceptedBy(SearchableFields whiteList, Filter... filters) {
		return CriteriaMother.withFilters(filters).validate(whiteList);
	}

	private static ValidatedCriteria accepted(Criteria criteria) {
		return criteria.validate(SearchableFieldsMother.whiteList());
	}

}

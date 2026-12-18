package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * A search (ADR-0039): the filters every result must meet (AND), the sorts applied in order, and
 * the page to return.
 * <p>
 * Invariants: the filters and the sorts are mandatory, may be empty and have no null elements; the
 * page is not negative (pages start at 0); and the size is between 1 and 100.
 */
public final class Criteria {

	private static final String FILTERS = "criteria.filters";
	private static final String SORTS = "criteria.sorts";
	private static final String PAGE = "criteria.page";
	private static final String SIZE = "criteria.size";

	private final List<Filter> filters;
	private final List<Sort> sorts;
	private final int page;
	private final int size;

	private Criteria(List<Filter> filters, List<Sort> sorts, int page, int size) {
		this.filters = Lists.require(ValueUtils.of(FILTERS, filters));
		this.sorts = Lists.require(ValueUtils.of(SORTS, sorts));
		this.page = PageSize.requirePage(PAGE, page);
		this.size = PageSize.requireSize(SIZE, size);
	}

	public static Criteria of(List<Filter> filters, List<Sort> sorts, int page, int size) {
		return new Criteria(filters, sorts, page, size);
	}

	/**
	 * The criteria accepted by the white list of a search (ADR-0062): every filter on a field of the
	 * white list, with an operator that field supports and values converted by its value object, and
	 * every sort on a sortable field. The filters are checked in order, and then the sorts; the first
	 * rejection is thrown.
	 *
	 * @throws InvalidFilterException if a filter is on a field that is not in the white list, uses an
	 * operator its field does not support, or has an invalid value
	 * @throws UnsupportedSortFieldException if a sort is on a field that is not in the white list or
	 * cannot be sorted by
	 */
	public ValidatedCriteria validate(SearchableFields whiteList) {
		Objects.requireNonNull(whiteList, "whiteList must not be null");
		List<ValidatedFilter> validatedFilters = whiteList.validate(filters, sorts);
		return new ValidatedCriteria(validatedFilters, sorts, page, size);
	}

	public List<Filter> filters() {
		return filters;
	}

	public List<Sort> sorts() {
		return sorts;
	}

	public int page() {
		return page;
	}

	public int size() {
		return size;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Criteria criteria && filters.equals(criteria.filters) && sorts.equals(criteria.sorts)
				&& page == criteria.page && size == criteria.size;
	}

	@Override
	public int hashCode() {
		return Objects.hash(filters, sorts, page, size);
	}

	@Override
	public String toString() {
		return "filters " + filters + ", sorts " + sorts + ", page " + page + ", size " + size;
	}

}

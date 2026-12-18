package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;
import java.util.Objects;

/**
 * A {@link Criteria} accepted by the white list of a search ({@link Criteria#validate}): every filter
 * is on a searchable field, with an operator that field supports and values already converted by the
 * value object of the field, and every sort is on a sortable field.
 * <p>
 * It can only be obtained through {@link Criteria#validate}, so a read repository that receives it
 * never runs a search that the white list has not accepted. Its sorts, page and size are those of
 * the criteria, which already enforces their rules.
 */
public final class ValidatedCriteria {

	private final List<ValidatedFilter> filters;
	private final List<Sort> sorts;
	private final int page;
	private final int size;

	/**
	 * Only {@link Criteria#validate} builds it, from a criteria that is already valid and filters the
	 * white list has accepted, so nothing is validated again.
	 */
	ValidatedCriteria(List<ValidatedFilter> filters, List<Sort> sorts, int page, int size) {
		this.filters = List.copyOf(filters);
		this.sorts = List.copyOf(sorts);
		this.page = page;
		this.size = size;
	}

	public List<ValidatedFilter> filters() {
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
		return other instanceof ValidatedCriteria criteria && filters.equals(criteria.filters)
				&& sorts.equals(criteria.sorts) && page == criteria.page && size == criteria.size;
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

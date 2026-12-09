package com.vromero.portfolio.order_service.order.application.search;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.Enums;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * A sort of the search, as text: the field and the name of the direction ({@code ASC} or
 * {@code DESC}). It is not validated here: the domain validates every part when the criteria is
 * built, and the read repository checks the field against its white list (ADR-0039).
 */
public record SearchSort(String field, String direction) {

	/** The sorts as domain sorts. Missing sorts are kept as {@code null}, for the domain to reject. */
	static List<Sort> toSorts(List<SearchSort> sorts) {
		return ValueUtils.ofNullable(sorts,
				all -> all.stream().map(sort -> ValueUtils.ofNullable(sort, SearchSort::toSort)).toList());
	}

	Sort toSort() {
		return Sort.of(field, Enums.of(Sort.DIRECTION, SortDirection.class, direction));
	}

}

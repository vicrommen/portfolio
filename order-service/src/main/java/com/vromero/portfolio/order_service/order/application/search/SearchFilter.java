package com.vromero.portfolio.order_service.order.application.search;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.Enums;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * A filter of the search, as text: the field, the name of the operator (for example, {@code EQ})
 * and its values. It is not validated here: the domain validates every part when the criteria is
 * built, and the read repository checks the field and the values against its white list (ADR-0039).
 */
public record SearchFilter(String field, String operator, List<String> values) {

	/** The filters as domain filters. Missing filters are kept as {@code null}, for the domain to reject. */
	static List<Filter> toFilters(List<SearchFilter> filters) {
		return ValueUtils.ofNullable(filters,
				all -> all.stream().map(filter -> ValueUtils.ofNullable(filter, SearchFilter::toFilter)).toList());
	}

	Filter toFilter() {
		return Filter.of(field, Enums.of(Filter.OPERATOR, FilterOperator.class, operator), values);
	}

}

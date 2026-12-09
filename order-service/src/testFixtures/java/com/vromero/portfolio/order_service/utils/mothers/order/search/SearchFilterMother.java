package com.vromero.portfolio.order_service.utils.mothers.order.search;

import com.vromero.portfolio.order_service.order.application.search.SearchFilter;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;

public final class SearchFilterMother {

	private SearchFilterMother() {
	}

	public static SearchFilter random() {
		return from(FilterMother.equalTo());
	}

	/** The text of the given filter, as a caller of the use case sends it. */
	public static SearchFilter from(Filter filter) {
		return new SearchFilter(filter.field(), filter.operator().name(), filter.values());
	}

	/** A filter with the given text as its operator. */
	public static SearchFilter withOperator(String operator) {
		SearchFilter filter = random();
		return new SearchFilter(filter.field(), operator, filter.values());
	}

}

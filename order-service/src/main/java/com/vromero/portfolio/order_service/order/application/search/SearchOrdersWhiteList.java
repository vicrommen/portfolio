package com.vromero.portfolio.order_service.order.application.search;

import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.BETWEEN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.EQ;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.IN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.NE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.NIN;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.timestamp.CreatedAt;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * White list of the fields the {@link SearchOrders} use case may search (ADR-0062). Any other
 * field, operator or sort is rejected before the read repository is called.
 */
final class SearchOrdersWhiteList {

	/**
	 * The bounds of a creation range are not creation moments, and may be in the future, so they are
	 * validated as restored moments.
	 */
	private static final SearchableFields INSTANCE = SearchableFields.of(
			SearchableField.filterable("customerId", ValueParser.uuid(CustomerId::of), EQ, IN),
			SearchableField.filterable("status", ValueParser.enumeration(OrderStatus.class), EQ, NE, IN, NIN),
			SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
					BETWEEN).andSortable());

	private SearchOrdersWhiteList() {
	}

	static SearchableFields instance() {
		return INSTANCE;
	}

}

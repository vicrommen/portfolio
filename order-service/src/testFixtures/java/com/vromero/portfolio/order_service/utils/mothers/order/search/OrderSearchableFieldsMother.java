package com.vromero.portfolio.order_service.utils.mothers.order.search;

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
 * Creates white lists of the searchable fields of an order for tests, so that adapters can be
 * tested with criteria accepted by a white list, as the use cases send them.
 */
public final class OrderSearchableFieldsMother {

	private OrderSearchableFieldsMother() {
	}

	/** Every searchable field of an order, with every operator it supports, and sortable when it can be. */
	public static SearchableFields whiteList() {
		return SearchableFields.of(
				SearchableField.filterable("customerId", ValueParser.uuid(CustomerId::of), EQ, IN),
				SearchableField.filterable("status", ValueParser.enumeration(OrderStatus.class), EQ, NE, IN, NIN),
				SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
						BETWEEN).andSortable());
	}

}

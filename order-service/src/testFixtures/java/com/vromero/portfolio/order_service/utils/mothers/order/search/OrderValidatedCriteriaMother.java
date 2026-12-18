package com.vromero.portfolio.order_service.utils.mothers.order.search;

import java.util.ArrayList;
import java.util.List;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

/**
 * Creates validated criteria of order searches for tests: the criteria of {@link CriteriaMother},
 * accepted by the white list of {@link OrderSearchableFieldsMother}, as the use cases send them.
 */
public final class OrderValidatedCriteriaMother {

	private OrderValidatedCriteriaMother() {
	}

	/**
	 * The given page, of the given size, of a search of the orders of the customer with the given
	 * filters and sorts. Tests that share the database restrict their searches to a customer of their
	 * own this way.
	 */
	public static ValidatedCriteria ofCustomer(CustomerId customerId, List<Filter> filters, List<Sort> sorts, int page,
			int size) {
		List<Filter> ofTheCustomer = new ArrayList<>();
		ofTheCustomer.add(OrderFilterMother.byCustomer(customerId));
		ofTheCustomer.addAll(filters);
		return CriteriaMother.page(page, size, ofTheCustomer, sorts).validate(OrderSearchableFieldsMother.whiteList());
	}

	/** The first page of a search of the orders of the customer with the given filters and sorts. */
	public static ValidatedCriteria ofCustomer(CustomerId customerId, List<Filter> filters, List<Sort> sorts) {
		return ofCustomer(customerId, filters, sorts, 0, CriteriaMother.size());
	}

}

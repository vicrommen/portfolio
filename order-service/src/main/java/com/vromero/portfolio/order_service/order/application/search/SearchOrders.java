package com.vromero.portfolio.order_service.order.application.search;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;

/**
 * Use case: search orders, one page at a time (ADR-0039).
 * <p>
 * Receives the search as text, builds its criteria and returns the page that the read repository
 * finds. The criteria and the read repository validate every part of the search.
 */
@Service
public class SearchOrders {

	private final OrderQueryRepository orderQueryRepository;

	public SearchOrders(OrderQueryRepository orderQueryRepository) {
		this.orderQueryRepository = orderQueryRepository;
	}

	/**
	 * The page of orders that meet every filter, sorted by the sorts and then by id. Pages start at 0;
	 * the size is between 1 and 100. The searchable fields are those of
	 * {@link OrderQueryRepository#search}.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the filters, the
	 * sorts, the page or the size are missing or invalid
	 */
	@Transactional(readOnly = true)
	public Page<Order> search(List<SearchFilter> filters, List<SearchSort> sorts, int page, int size) {
		Criteria criteria = Criteria.of(SearchFilter.toFilters(filters), SearchSort.toSorts(sorts), page, size);
		return orderQueryRepository.search(criteria);
	}

}

package com.vromero.portfolio.order_service.order.application.search;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;

/**
 * Use case: search orders, one page at a time (ADR-0039).
 * <p>
 * Receives the search as a {@link Criteria} of the shared kernel, which adapters build (ADR-0043),
 * checks its fields, operators and values against {@link SearchOrdersWhiteList} (ADR-0062), and
 * returns the page that the read repository finds.
 */
@Service
public class SearchOrders {

	private final OrderQueryRepository orderQueryRepository;

	public SearchOrders(OrderQueryRepository orderQueryRepository) {
		this.orderQueryRepository = orderQueryRepository;
	}

	/**
	 * The page of orders that meet every filter of the criteria, sorted by its sorts and then by id.
	 * The searchable fields are those of {@link SearchOrdersWhiteList}.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if a filter or a sort
	 * uses a field, an operator or a value that the white list does not accept
	 */
	@Transactional(readOnly = true)
	public Page<Order> search(Criteria criteria) {
		return orderQueryRepository.search(criteria.validate(SearchOrdersWhiteList.instance()));
	}

}

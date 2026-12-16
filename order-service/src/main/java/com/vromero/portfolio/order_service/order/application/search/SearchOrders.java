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
 * Receives the search as a {@link Criteria} of the shared kernel, which adapters build and validate
 * (ADR-0043), and returns the page that the read repository finds. The read repository checks the
 * fields, operators and values of the search against its white list (ADR-0062).
 */
@Service
public class SearchOrders {

	private final OrderQueryRepository orderQueryRepository;

	public SearchOrders(OrderQueryRepository orderQueryRepository) {
		this.orderQueryRepository = orderQueryRepository;
	}

	/**
	 * The page of orders that meet every filter of the criteria, sorted by its sorts and then by id.
	 * The searchable fields are those of {@link OrderQueryRepository#search}.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if a filter or a sort
	 * uses a field, an operator or a value that the read repository does not accept
	 */
	@Transactional(readOnly = true)
	public Page<Order> search(Criteria criteria) {
		return orderQueryRepository.search(criteria);
	}

}

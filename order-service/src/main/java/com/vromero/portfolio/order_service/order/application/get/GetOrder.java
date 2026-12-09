package com.vromero.portfolio.order_service.order.application.get;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderNotFoundException;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;

/**
 * Use case: get an order, with the version that a client sends back when it changes it (ADR-0036).
 */
@Service
public class GetOrder {

	private final OrderQueryRepository orderQueryRepository;

	public GetOrder(OrderQueryRepository orderQueryRepository) {
		this.orderQueryRepository = orderQueryRepository;
	}

	/**
	 * The order with that id, with its stored version.
	 *
	 * @throws OrderNotFoundException if the order does not exist
	 */
	@Transactional(readOnly = true)
	public Order get(UUID orderId) {
		OrderId id = OrderId.of(orderId);
		return orderQueryRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
	}

}

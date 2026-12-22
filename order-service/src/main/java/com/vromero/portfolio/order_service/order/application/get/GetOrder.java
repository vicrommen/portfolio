package com.vromero.portfolio.order_service.order.application.get;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderNotFoundException;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;

/**
 * Use case: get an order, with the version that a client sends back when it changes it (ADR-0036).
 * <p>
 * Logs each order read at {@code DEBUG}: a read changes nothing, so it is only of interest when looking
 * into a problem. An order that does not exist is not logged here: the API logs every error it answers
 * (ADR-0064).
 */
@Service
public class GetOrder {

	private static final Logger log = LoggerFactory.getLogger(GetOrder.class);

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
		Order order = orderQueryRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
		log.debug("Order {} read in status {} with version {}", order.id(), order.status(), order.version());
		return order;
	}

}

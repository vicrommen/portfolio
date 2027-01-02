package com.vromero.portfolio.order_service.order.application.confirm;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderNotFoundException;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: an order is confirmed, once every step that processes it has accepted it.
 * <p>
 * Loads the order, confirms it and, only if it changed, stores it and publishes its {@code OrderConfirmed}
 * event through the outbox, in one transaction (ADR-0035). If another transaction changes the order
 * meanwhile, it is not stored (ADR-0036).
 * <p>
 * Logs each order confirmed, with its id and its new version, and at {@code DEBUG} each request that leaves
 * the order unchanged, such as a repeated one.
 */
@Service
public class ConfirmOrder {

	private static final Logger log = LoggerFactory.getLogger(ConfirmOrder.class);

	private static final String ORDER_ID = "orderId";

	private final OrderQueryRepository orderQueryRepository;
	private final OrderRepository orderRepository;
	private final EventPublisher eventPublisher;
	private final Clock clock;

	public ConfirmOrder(OrderQueryRepository orderQueryRepository, OrderRepository orderRepository,
			EventPublisher eventPublisher, Clock clock) {
		this.orderQueryRepository = orderQueryRepository;
		this.orderRepository = orderRepository;
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	/**
	 * Confirms the order.
	 *
	 * @return the order as stored, with its new version, or unchanged, with its current version, if it was
	 * already confirmed
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is missing or invalid
	 * @throws OrderNotFoundException if the order does not exist
	 * @throws com.vromero.portfolio.order_service.order.domain.status.OrderStatusNotAllowedException if the
	 * order is neither pending nor confirmed
	 */
	@Transactional
	public Order confirm(UUID orderId) {
		OrderId id = requireNonNull(ValueUtils.of(ORDER_ID, OrderId.of(orderId)));
		Order order = orderQueryRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));

		Result<Order, OrderEvent> result = order.confirm(clock);

		if (!result.changed()) {
			log.debug("Order {} unchanged: already confirmed, in version {}", order.id(), order.version());
			return result.value();
		}
		Order saved = orderRepository.save(result.value());
		result.event().ifPresent(eventPublisher::publish);
		log.info("Order {} confirmed, in version {}", saved.id(), saved.version());
		return saved;
	}

}

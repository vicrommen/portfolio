package com.vromero.portfolio.order_service.order.application.requestcancellation;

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
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Use case: a customer requests the cancellation of an order.
 * <p>
 * Loads the order, requests its cancellation on top of the version the customer read and, only if it
 * changed, stores it and publishes its {@code OrderCancellationRequested} event through the outbox, in
 * one transaction (ADR-0035). The order is stored only if that version is still the stored one
 * (ADR-0036).
 * <p>
 * Logs each cancellation requested, with the id of the order, its new status and its new version, and
 * at {@code DEBUG} each request that leaves the order unchanged, such as a repeated request. The reason
 * is free text written by the customer, which may hold personal data, so it is never logged. A rejected
 * request is not logged here: the API logs every error it answers (ADR-0064).
 */
@Service
public class RequestOrderCancellation {

	private static final Logger log = LoggerFactory.getLogger(RequestOrderCancellation.class);

	private final OrderQueryRepository orderQueryRepository;
	private final OrderRepository orderRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public RequestOrderCancellation(OrderQueryRepository orderQueryRepository, OrderRepository orderRepository,
			OutboxPublisher outboxPublisher, Clock clock) {
		this.orderQueryRepository = orderQueryRepository;
		this.orderRepository = orderRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Requests the cancellation of the order with the given reason, based on the version of the order
	 * that the customer read.
	 *
	 * @return the order as stored, with its new version, or unchanged, with its current version, if its
	 * cancellation was already requested with the same reason
	 * @throws OrderNotFoundException if the order does not exist
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the version or the
	 * reason is missing or invalid
	 * @throws com.vromero.portfolio.order_service.order.domain.status.OrderStatusNotAllowedException if
	 * the status of the order does not allow it
	 */
	@Transactional
	public Order request(UUID orderId, Long expectedVersion, String reason) {
		OrderId id = OrderId.of(orderId);
		Order order = orderQueryRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));

		Result<Order, OrderEvent> result = order.requestCancellation(Version.of(expectedVersion),
				CancellationReason.of(reason), clock);

		if (!result.changed()) {
			log.debug("Cancellation of order {} unchanged: already requested with that reason, in version {}",
					order.id(), order.version());
			return result.value();
		}
		Order saved = orderRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Cancellation of order {} requested, now in status {} with version {}", saved.id(), saved.status(),
				saved.version());
		return saved;
	}

}

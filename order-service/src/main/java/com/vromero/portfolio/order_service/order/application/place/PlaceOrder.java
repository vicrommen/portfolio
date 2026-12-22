package com.vromero.portfolio.order_service.order.application.place;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.shared_kernel.application.metrics.Metrics;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: a customer places a new order.
 * <p>
 * Receives the order as scalars, builds its value objects, places it, stores it and publishes its
 * {@code OrderPlaced} event through the outbox, in one transaction, and records it in the business
 * metrics ({@link PlaceOrderMetrics}). Every part is validated by the domain, which rejects invalid input
 * with a domain exception.
 * <p>
 * Logs each order placed, with its id, its customer and its number of lines: no personal data, such as
 * the address. A rejected order is not logged here: the API logs every error it answers (ADR-0064).
 */
@Service
public class PlaceOrder {

	private static final Logger log = LoggerFactory.getLogger(PlaceOrder.class);

	private final OrderRepository orderRepository;
	private final OutboxPublisher outboxPublisher;
	private final PlaceOrderMetrics metrics;
	private final Clock clock;

	public PlaceOrder(OrderRepository orderRepository, OutboxPublisher outboxPublisher, Metrics metrics,
			Clock clock) {
		this.orderRepository = orderRepository;
		this.outboxPublisher = outboxPublisher;
		this.metrics = new PlaceOrderMetrics(metrics);
		this.clock = clock;
	}

	/**
	 * Places and stores a new order. {@code line2} and {@code region} are optional ({@code null} when
	 * absent); {@code country} is an ISO 3166-1 alpha-2 code (for example, {@code ES}).
	 *
	 * @return the new order as stored, with its version
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if any part is missing
	 * or invalid
	 */
	@Transactional
	public Order place(UUID customerId, List<Line> lines, String line1, String line2, String city, String region,
			String postalCode, String country) {

		Result<Order, OrderEvent> result = Order.place(
				CustomerId.of(customerId),
				Line.toOrderLines(lines),
				Address.of(line1, line2, city, region, postalCode, country),
				clock);

		Order saved = orderRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		metrics.placed(saved);
		log.info("Order {} placed by customer {} with {} lines", saved.id(), saved.customerId(),
				saved.lines().value().size());
		return saved;
	}

}

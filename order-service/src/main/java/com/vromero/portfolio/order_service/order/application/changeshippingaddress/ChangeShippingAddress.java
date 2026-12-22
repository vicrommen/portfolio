package com.vromero.portfolio.order_service.order.application.changeshippingaddress;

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
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Use case: a customer changes the shipping address of an order.
 * <p>
 * Loads the order, changes its shipping address on top of the version the customer read and, only if
 * it changed, stores it and publishes its {@code ShippingAddressChanged} event through the outbox, in
 * one transaction. The order is stored only if that version is still the stored one (ADR-0036).
 * <p>
 * Logs each address changed, with the id of the order and its new version, and at {@code DEBUG} each
 * change that leaves the order unchanged, such as a repeated request. The address itself is personal
 * data, so it is never logged. A rejected change is not logged here: the API logs every error it answers
 * (ADR-0064).
 */
@Service
public class ChangeShippingAddress {

	private static final Logger log = LoggerFactory.getLogger(ChangeShippingAddress.class);

	private final OrderQueryRepository orderQueryRepository;
	private final OrderRepository orderRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public ChangeShippingAddress(OrderQueryRepository orderQueryRepository, OrderRepository orderRepository,
			OutboxPublisher outboxPublisher, Clock clock) {
		this.orderQueryRepository = orderQueryRepository;
		this.orderRepository = orderRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Changes the shipping address of the order, based on the version of the order that the customer
	 * read. {@code line2} and {@code region} are optional ({@code null} when absent); {@code country}
	 * is an ISO 3166-1 alpha-2 code (for example, {@code ES}).
	 *
	 * @return the order as stored, with its new version, or unchanged, with its current version, if it
	 * already has that address
	 * @throws OrderNotFoundException if the order does not exist
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the version or any
	 * part of the address is missing or invalid
	 * @throws com.vromero.portfolio.order_service.order.domain.status.OrderStatusNotAllowedException if
	 * the status of the order does not allow it
	 */
	@Transactional
	public Order change(UUID orderId, Long expectedVersion, String line1, String line2, String city, String region,
			String postalCode, String country) {

		OrderId id = OrderId.of(orderId);
		Order order = orderQueryRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));

		Result<Order, OrderEvent> result = order.changeShippingAddress(
				Version.of(expectedVersion),
				Address.of(line1, line2, city, region, postalCode, country),
				clock);

		if (!result.changed()) {
			log.debug("Shipping address of order {} unchanged: it already has that address, in version {}",
					order.id(), order.version());
			return result.value();
		}
		Order saved = orderRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Shipping address of order {} changed, in version {}", saved.id(), saved.version());
		return saved;
	}

}

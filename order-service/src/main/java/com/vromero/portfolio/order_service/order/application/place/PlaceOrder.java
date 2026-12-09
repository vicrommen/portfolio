package com.vromero.portfolio.order_service.order.application.place;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine;
import com.vromero.portfolio.order_service.order.domain.address.City;
import com.vromero.portfolio.order_service.order.domain.address.PostalCode;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.domain.address.ShippingCountry;

/**
 * Use case: a customer places a new order.
 * <p>
 * Receives the order as scalars, builds its value objects, places it and stores it, in one
 * transaction. Every part is validated by the domain, which rejects invalid input with a domain
 * exception. The {@code OrderPlaced} event is not published yet.
 */
@Service
public class PlaceOrder {

	private final OrderRepository orderRepository;
	private final Clock clock;

	public PlaceOrder(OrderRepository orderRepository, Clock clock) {
		this.orderRepository = orderRepository;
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

		Order order = Order.place(
				CustomerId.of(customerId),
				Line.toOrderLines(lines),
				toShippingAddress(line1, line2, city, region, postalCode, country),
				clock)
				.value();

		return orderRepository.save(order);
	}

	private static Address toShippingAddress(String line1, String line2, String city, String region,
			String postalCode, String country) {
		return Address.of(
				AddressLine.of(line1),
				AddressLine.of(line2),
				City.of(city),
				Region.of(region),
				PostalCode.of(postalCode),
				ShippingCountry.of(country));
	}

}

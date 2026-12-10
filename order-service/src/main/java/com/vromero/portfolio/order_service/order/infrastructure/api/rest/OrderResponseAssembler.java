package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * Builds the response of an order from the aggregate, so that every controller answers an order in
 * the same way. Its lines and shipping address are built by {@link OrderLineResponseAssembler} and
 * {@link AddressResponseAssembler}.
 * <p>
 * The reasons are {@code null} while the order has none. The version is not converted: it travels in
 * the {@code ETag} header (ADR-0048).
 */
public final class OrderResponseAssembler {

	private OrderResponseAssembler() {
	}

	/** The response of an order, with its lines in the same order. */
	public static OrderResponse toResponse(Order order) {
		Objects.requireNonNull(order, "order must not be null");
		return new OrderResponse(order.id().value(), order.customerId().value(), order.status().name(),
				order.lines().value().stream().map(OrderLineResponseAssembler::toResponse).toList(),
				MoneyResponse.of(order.total()), AddressResponseAssembler.toResponse(order.shippingAddress()),
				ValueUtils.ofNullable(order.cancellationReason(), CancellationReason::value),
				ValueUtils.ofNullable(order.rejectionReason(), RejectionReason::value), order.createdAt().value(),
				order.updatedAt().value());
	}

}

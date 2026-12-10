package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * Builds the response of an order line, so that every response that contains one answers it in the
 * same way.
 */
public final class OrderLineResponseAssembler {

	private OrderLineResponseAssembler() {
	}

	/** The response of a line, with its total. */
	public static OrderLineResponse toResponse(OrderLine line) {
		Objects.requireNonNull(line, "line must not be null");
		return new OrderLineResponse(line.productId().value(), line.productName().value(),
				MoneyResponse.of(line.unitPrice()), line.quantity().value(), MoneyResponse.of(line.total()));
	}

}

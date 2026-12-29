package com.vromero.portfolio.order_service.order.infrastructure.api.rest.place;

import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/** A line of the request that places an order. The name and the price of the product are not received. */
public record PlaceOrderLineRequest(UUID productId, Integer quantity) {

	/** The lines as the use case receives them. Missing lines are kept as {@code null}, for the domain to reject. */
	static List<Line> toLines(List<PlaceOrderLineRequest> lines) {
		return ValueUtils.ofNullable(lines,
				all -> all.stream().map(line -> ValueUtils.ofNullable(line, PlaceOrderLineRequest::toLine)).toList());
	}

	Line toLine() {
		return new Line(productId, quantity);
	}

}

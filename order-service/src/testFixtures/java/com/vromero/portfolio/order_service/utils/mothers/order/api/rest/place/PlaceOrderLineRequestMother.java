package com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place;

import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.place.PlaceOrderLineRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.place.LineMother;

/**
 * Creates {@link PlaceOrderLineRequest} instances for tests: valid lines, and copies of a line with
 * one value changed, for the scenarios that reject it.
 */
public final class PlaceOrderLineRequestMother {

	private PlaceOrderLineRequestMother() {
	}

	public static PlaceOrderLineRequest random() {
		return from(LineMother.random());
	}

	/** The request of the given line, as a client sends it. */
	public static PlaceOrderLineRequest from(Line line) {
		return new PlaceOrderLineRequest(line.productId(), line.quantity());
	}

	/** The request of the given domain line, as a client sends it. */
	public static PlaceOrderLineRequest from(OrderLine line) {
		return from(LineMother.from(line));
	}

	public static PlaceOrderLineRequest withProductId(PlaceOrderLineRequest line, UUID productId) {
		return new PlaceOrderLineRequest(productId, line.quantity());
	}

	public static PlaceOrderLineRequest withQuantity(PlaceOrderLineRequest line, Integer quantity) {
		return new PlaceOrderLineRequest(line.productId(), quantity);
	}

}

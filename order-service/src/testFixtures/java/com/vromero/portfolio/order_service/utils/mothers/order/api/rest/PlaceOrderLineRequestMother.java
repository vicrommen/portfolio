package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.PlaceOrderLineRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.place.LineMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

public final class PlaceOrderLineRequestMother {

	private PlaceOrderLineRequestMother() {
	}

	public static PlaceOrderLineRequest random() {
		return from(LineMother.random());
	}

	/** The request of the given line, as a client sends it. */
	public static PlaceOrderLineRequest from(Line line) {
		return new PlaceOrderLineRequest(line.productId(), line.productName(),
				new MoneyRequest(line.unitPrice(), line.currency()), line.quantity());
	}

	/** The request of the given order line, as a client sends it. */
	public static PlaceOrderLineRequest from(OrderLine line) {
		return new PlaceOrderLineRequest(line.productId().value(), line.productName().value(),
				new MoneyRequest(line.unitPrice().amount(), line.unitPrice().currency()), line.quantity().value());
	}

	/** A line without unit price. */
	public static PlaceOrderLineRequest withoutUnitPrice() {
		PlaceOrderLineRequest line = random();
		return new PlaceOrderLineRequest(line.productId(), line.productName(), null, line.quantity());
	}

}

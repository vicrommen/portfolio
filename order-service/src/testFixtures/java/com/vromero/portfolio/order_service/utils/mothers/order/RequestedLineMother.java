package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.Quantity;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLine;

/**
 * Creates {@link RequestedLine} instances for tests, built from the mothers of its parts.
 */
public final class RequestedLineMother {

	private RequestedLineMother() {
	}

	public static RequestedLine random() {
		return of(ProductIdMother.random(), QuantityMother.random());
	}

	/** What the customer asks for in the given line of an order. */
	public static RequestedLine from(OrderLine line) {
		return of(line.productId(), line.quantity());
	}

	/** A line with the given parts, for scenarios about missing parts. */
	public static RequestedLine of(ProductId productId, Quantity quantity) {
		return RequestedLine.of(productId, quantity);
	}

}

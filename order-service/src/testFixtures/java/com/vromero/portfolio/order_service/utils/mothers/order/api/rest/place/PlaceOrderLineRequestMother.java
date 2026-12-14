package com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.place.PlaceOrderLineRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.place.LineMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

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
		return new PlaceOrderLineRequest(line.productId(), line.productName(),
				new MoneyRequest(line.unitPrice(), line.currency()), line.quantity());
	}

	/** The request of the given domain line, as a client sends it. */
	public static PlaceOrderLineRequest from(OrderLine line) {
		return from(LineMother.from(line));
	}

	/** A line without unit price. */
	public static PlaceOrderLineRequest withoutUnitPrice() {
		return withUnitPrice(random(), null);
	}

	public static PlaceOrderLineRequest withProductId(PlaceOrderLineRequest line, UUID productId) {
		return new PlaceOrderLineRequest(productId, line.productName(), line.unitPrice(), line.quantity());
	}

	public static PlaceOrderLineRequest withProductName(PlaceOrderLineRequest line, String productName) {
		return new PlaceOrderLineRequest(line.productId(), productName, line.unitPrice(), line.quantity());
	}

	public static PlaceOrderLineRequest withUnitPrice(PlaceOrderLineRequest line, MoneyRequest unitPrice) {
		return new PlaceOrderLineRequest(line.productId(), line.productName(), unitPrice, line.quantity());
	}

	/** The line with the amount of its unit price changed, in the same currency. */
	public static PlaceOrderLineRequest withAmount(PlaceOrderLineRequest line, BigDecimal amount) {
		return withUnitPrice(line, new MoneyRequest(amount, line.unitPrice().currency()));
	}

	/** The line with the currency of its unit price changed, for the same amount. */
	public static PlaceOrderLineRequest withCurrency(PlaceOrderLineRequest line, Currency currency) {
		return withUnitPrice(line, new MoneyRequest(line.unitPrice().amount(), currency));
	}

	public static PlaceOrderLineRequest withQuantity(PlaceOrderLineRequest line, Integer quantity) {
		return new PlaceOrderLineRequest(line.productId(), line.productName(), line.unitPrice(), quantity);
	}

}

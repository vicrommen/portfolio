package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.PlaceOrderLineRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.place.LineMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Creates {@link PlaceOrderLineRequest} instances for tests. Each {@code withX} method returns a valid
 * line with a single part changed, which may be invalid or missing, for scenarios about that part.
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

	/** The request of the given order line, as a client sends it. */
	public static PlaceOrderLineRequest from(OrderLine line) {
		return new PlaceOrderLineRequest(line.productId().value(), line.productName().value(),
				new MoneyRequest(line.unitPrice().amount(), line.unitPrice().currency()), line.quantity().value());
	}

	public static PlaceOrderLineRequest withProductId(UUID productId) {
		PlaceOrderLineRequest line = random();
		return new PlaceOrderLineRequest(productId, line.productName(), line.unitPrice(), line.quantity());
	}

	public static PlaceOrderLineRequest withProductName(String productName) {
		PlaceOrderLineRequest line = random();
		return new PlaceOrderLineRequest(line.productId(), productName, line.unitPrice(), line.quantity());
	}

	public static PlaceOrderLineRequest withUnitPrice(MoneyRequest unitPrice) {
		PlaceOrderLineRequest line = random();
		return new PlaceOrderLineRequest(line.productId(), line.productName(), unitPrice, line.quantity());
	}

	/** A line with a unit price of the given amount, in euros. */
	public static PlaceOrderLineRequest withUnitPriceAmount(String amount) {
		return withUnitPrice(new MoneyRequest(new BigDecimal(amount), Currency.getInstance("EUR")));
	}

	/** A line with a valid unit price, in the given currency. */
	public static PlaceOrderLineRequest withUnitPriceCurrency(Currency currency) {
		return withUnitPrice(new MoneyRequest(new BigDecimal("10"), currency));
	}

	public static PlaceOrderLineRequest withQuantity(Integer quantity) {
		PlaceOrderLineRequest line = random();
		return new PlaceOrderLineRequest(line.productId(), line.productName(), line.unitPrice(), quantity);
	}

	/** A line without unit price. */
	public static PlaceOrderLineRequest withoutUnitPrice() {
		return withUnitPrice(null);
	}

}

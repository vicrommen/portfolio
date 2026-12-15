package com.vromero.portfolio.order_service.order.infrastructure.api.rest.place;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * A line of the request that places an order. The unit price is what the domain calls the
 * {@code price} of a line.
 */
public record PlaceOrderLineRequest(UUID productId, String productName, @DomainName("price") MoneyRequest unitPrice,
		Integer quantity) {

	/** The lines as the use case receives them. Missing lines are kept as {@code null}, for the domain to reject. */
	static List<Line> toLines(List<PlaceOrderLineRequest> lines) {
		return ValueUtils.ofNullable(lines,
				all -> all.stream().map(line -> ValueUtils.ofNullable(line, PlaceOrderLineRequest::toLine)).toList());
	}

	Line toLine() {
		BigDecimal amount = unitPrice == null ? null : unitPrice.amount();
		Currency currency = unitPrice == null ? null : unitPrice.currency();
		return new Line(productId, productName, amount, currency, quantity);
	}

}

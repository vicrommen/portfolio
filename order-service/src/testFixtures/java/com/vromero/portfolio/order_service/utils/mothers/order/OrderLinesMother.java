package com.vromero.portfolio.order_service.utils.mothers.order;

import java.util.List;
import java.util.stream.Stream;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;

/**
 * Creates {@link OrderLines} instances for tests, built from the mothers of the lines.
 */
public final class OrderLinesMother {

	private OrderLinesMother() {
	}

	/** Two lines of different products, in euros. */
	public static OrderLines random() {
		return of(OrderLineMother.random(), OrderLineMother.random());
	}

	/** Lines of the given number of different products, in euros. */
	public static OrderLines ofProducts(int count) {
		return OrderLines.of(Stream.generate(OrderLineMother::random).limit(count).toList());
	}

	public static OrderLines of(OrderLine... lines) {
		return OrderLines.of(List.of(lines));
	}

}

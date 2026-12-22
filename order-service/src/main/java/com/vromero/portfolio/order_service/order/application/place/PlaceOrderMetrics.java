package com.vromero.portfolio.order_service.order.application.place;

import java.util.Map;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.shared_kernel.application.metrics.Metrics;

/**
 * The business metrics of placing an order, for the people who follow the business: what each order
 * placed records, through the {@link Metrics} port.
 * <ul>
 * <li>{@value #AMOUNT}: the total of the order, tagged with its {@code currency}. Its count is the number
 * of orders placed.</li>
 * <li>{@value #PRODUCT_UNITS}: the units ordered of each product, tagged with its {@code product.id}, so
 * a backend can answer how many units of a product were ordered in a period.</li>
 * </ul>
 */
class PlaceOrderMetrics {

	static final String AMOUNT = "orders.placed.amount";
	static final String PRODUCT_UNITS = "orders.placed.product.units";

	private final Metrics metrics;

	PlaceOrderMetrics(Metrics metrics) {
		this.metrics = metrics;
	}

	/** Records the given order, just placed. */
	void placed(Order order) {
		metrics.record(AMOUNT, order.total().amount().doubleValue(),
				Map.of("currency", order.total().currency().getCurrencyCode()));
		for (OrderLine line : order.lines().value()) {
			metrics.increment(PRODUCT_UNITS, line.quantity().value(),
					Map.of("product.id", line.productId().value().toString()));
		}
	}

}

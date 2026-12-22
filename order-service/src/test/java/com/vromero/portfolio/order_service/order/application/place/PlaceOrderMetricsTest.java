package com.vromero.portfolio.order_service.order.application.place;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.application.metrics.Metrics;

class PlaceOrderMetricsTest {

	/** A metric as the port receives it. */
	record Recorded(String kind, String name, double value, Map<String, String> tags) {
	}

	/** Keeps the metrics it receives, in order. */
	static class RecordingMetrics implements Metrics {

		private final List<Recorded> recorded = new ArrayList<>();

		@Override
		public void increment(String name, double amount, Map<String, String> tags) {
			recorded.add(new Recorded("counter", name, amount, tags));
		}

		@Override
		public void record(String name, double value, Map<String, String> tags) {
			recorded.add(new Recorded("distribution", name, value, tags));
		}

	}

	private final RecordingMetrics metrics = new RecordingMetrics();

	@Test
	void recordsTheAmountOfTheOrderByItsCurrency() {
		// Given a placed order
		Order order = OrderMother.random();

		// When it is recorded
		new PlaceOrderMetrics(metrics).placed(order);

		// Then its total is recorded in the distribution of the amounts, tagged with its currency
		assertThat(metrics.recorded).contains(new Recorded("distribution", "orders.placed.amount",
				order.total().amount().doubleValue(), Map.of("currency", order.total().currency().getCurrencyCode())));
	}

	@Test
	void countsTheUnitsOfEachProductOfTheOrder() {
		// Given a placed order with two products
		Order order = OrderMother.random();

		// When it is recorded
		new PlaceOrderMetrics(metrics).placed(order);

		// Then the units of each product are added to its counter, tagged with the id of the product
		List<Recorded> expected = new ArrayList<>();
		for (OrderLine line : order.lines().value()) {
			expected.add(new Recorded("counter", "orders.placed.product.units", line.quantity().value(),
					Map.of("product.id", line.productId().value().toString())));
		}
		assertThat(metrics.recorded).filteredOn(recorded -> recorded.kind().equals("counter"))
				.containsExactlyElementsOf(expected);
	}

}

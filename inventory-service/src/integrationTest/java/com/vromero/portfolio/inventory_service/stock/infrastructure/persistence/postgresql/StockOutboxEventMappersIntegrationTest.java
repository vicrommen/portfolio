package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

/**
 * The mappers of the events of the stock registered in the application: every event that the stock
 * emits can be stored in the outbox. The events are a sealed interface, so the test reads them from it
 * and a new event without a mapper fails here instead of when it is first published.
 */
class StockOutboxEventMappersIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private List<OutboxEventMapper<?>> mappers;

	@Test
	void translateEveryEventOfTheStockOnce() {
		// Given every event that the stock emits
		Class<?>[] events = StockEvent.class.getPermittedSubclasses();

		// When the events translated by the registered mappers are read
		List<Class<?>> translated = mappers.stream()
				.<Class<?>>map(OutboxEventMapper::eventType)
				.filter(StockEvent.class::isAssignableFrom)
				.toList();

		// Then each event is translated by exactly one mapper
		assertThat(translated).containsExactlyInAnyOrder(events);
	}

}

package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.order_service.AbstractIntegrationTest;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

/**
 * The mappers of the events of the order registered in the application: every event that the order
 * emits can be stored in the outbox. The events are a sealed interface, so the test reads them from it
 * and a new event without a mapper fails here instead of when it is first published.
 */
class OrderOutboxEventMappersIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private List<OutboxEventMapper<?>> mappers;

	@Test
	void translateEveryEventOfTheOrderOnce() {
		// Given every event that the order emits
		Class<?>[] events = OrderEvent.class.getPermittedSubclasses();

		// When the events translated by the registered mappers are read
		List<Class<?>> translated = mappers.stream()
				.<Class<?>>map(OutboxEventMapper::eventType)
				.filter(OrderEvent.class::isAssignableFrom)
				.toList();

		// Then each event is translated by exactly one mapper
		assertThat(translated).containsExactlyInAnyOrder(events);
	}

}

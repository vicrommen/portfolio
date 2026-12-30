package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

/**
 * The mappers of the events of the adjustment registered in the application: every event that the adjustment
 * emits can be stored in the outbox. The events are a sealed interface, so the test reads them from it
 * and a new event without a mapper fails here instead of when it is first published.
 */
class AdjustmentOutboxEventMappersIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private List<OutboxEventMapper<?>> mappers;

	@Test
	void translateEveryEventOfTheAdjustmentOnce() {
		// Given every event that the adjustment emits
		Class<?>[] events = AdjustmentEvent.class.getPermittedSubclasses();

		// When the events translated by the registered mappers are read
		List<Class<?>> translated = mappers.stream()
				.<Class<?>>map(OutboxEventMapper::eventType)
				.filter(AdjustmentEvent.class::isAssignableFrom)
				.toList();

		// Then each event is translated by exactly one mapper
		assertThat(translated).containsExactlyInAnyOrder(events);
	}

}

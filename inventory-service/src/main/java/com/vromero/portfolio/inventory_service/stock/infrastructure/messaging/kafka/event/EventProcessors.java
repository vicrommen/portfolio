package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * The {@link EventProcessor}s of the service, by the name of their event.
 */
@Component
class EventProcessors {

	private final Map<String, EventProcessor<?>> processorsByEventName;

	/**
	 * @throws IllegalStateException if two processors process the same event
	 */
	EventProcessors(ObjectProvider<EventProcessor<?>> processors) {
		this.processorsByEventName = processors.stream()
				.collect(Collectors.toUnmodifiableMap(EventProcessor::eventName, processor -> processor,
						(first, second) -> {
							throw new IllegalStateException("Two event processors process " + first.eventName() + ": "
									+ first.getClass().getName() + " and " + second.getClass().getName());
						}));
	}

	/** The processor of the event with the given name, or empty if this service does not process it. */
	Optional<EventProcessor<?>> find(String eventName) {
		return Optional.ofNullable(processorsByEventName.get(eventName));
	}

}

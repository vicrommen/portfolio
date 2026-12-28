package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;

/**
 * Listens to the events of the products of catalog-service, and passes each one to its
 * {@link EventProcessor}. The topic carries every event of a product (ADR-0086): those without a processor
 * are ignored, without reading their payload.
 * <p>
 * An event already processed is rejected by its use case, which rolls back its transaction, and discarded
 * here, so it is never retried (ADR-0111).
 */
@Component
class ProductEventsListener {

	private static final Logger log = LoggerFactory.getLogger(ProductEventsListener.class);

	private final EventParser eventParser;
	private final EventProcessors eventProcessors;

	ProductEventsListener(EventParser eventParser, EventProcessors eventProcessors) {
		this.eventParser = eventParser;
		this.eventProcessors = eventProcessors;
	}

	@KafkaListener(topics = "catalog-service.product.events")
	void listen(ConsumerRecord<String, String> message) {
		String eventName = eventParser.eventName(message);
		eventProcessors.find(eventName).ifPresentOrElse(
				processor -> process(processor, message),
				() -> log.debug("Event {} of product {} ignored: it has no processor", eventName, message.key()));
	}

	private <E> void process(EventProcessor<E> processor, ConsumerRecord<String, String> message) {
		try {
			processor.process(eventParser.parse(message, processor.payloadType()));
		}
		catch (MessageAlreadyProcessedException repeated) {
			log.debug("Event {} of product {} discarded: {}", processor.eventName(), message.key(),
					repeated.getMessage());
		}
	}

}

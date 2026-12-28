package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

/**
 * Processes one version of an event of another service. Each processor is a Spring bean, found by the name of
 * its event, so a new event is processed by declaring its processor.
 *
 * @param <E> the payload of the event
 */
public interface EventProcessor<E> {

	/** The type of the event as its producer publishes it (ADR-0082): for example, {@code product.created.v1}. */
	String eventName();

	/** The class that the payload of the event is read into. */
	Class<E> payloadType();

	void process(Event<E> event);

}

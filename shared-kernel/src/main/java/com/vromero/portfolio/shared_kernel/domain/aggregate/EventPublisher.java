package com.vromero.portfolio.shared_kernel.domain.aggregate;

import java.util.List;

/**
 * Publishes the domain events of a microservice through its outbox: the event is stored in the same
 * transaction as the change of the aggregate that emitted it, and published to other services later.
 */
public interface EventPublisher {

	/** Publishes a single event, as {@link #publishAll} does. */
	default void publish(DomainEvent event) {
		publishAll(List.of(event));
	}

	/** Stores the given events in the outbox at once, all of them or none, in the current transaction. */
	void publishAll(List<? extends DomainEvent> events);

}

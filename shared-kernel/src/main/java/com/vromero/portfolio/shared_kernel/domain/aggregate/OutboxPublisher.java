package com.vromero.portfolio.shared_kernel.domain.aggregate;

/**
 * Publishes the domain events of a microservice through its outbox: the event is stored in the same
 * transaction as the change of the aggregate that emitted it, and published to other services later.
 */
public interface OutboxPublisher {

	/** Stores the given event in the outbox, in the current transaction. */
	void publish(DomainEvent event);

}

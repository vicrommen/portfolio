package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Observes the events published through the outbox, whatever adapter stores them: for example, to count
 * them. Each observer is a Spring bean; {@link ObservedOutboxPublisher} notifies every one of them.
 */
@FunctionalInterface
public interface OutboxPublisherObserver {

	/**
	 * The given event was stored in the outbox, in the transaction of the caller, which may still be rolled
	 * back.
	 */
	void published(DomainEvent event);

}

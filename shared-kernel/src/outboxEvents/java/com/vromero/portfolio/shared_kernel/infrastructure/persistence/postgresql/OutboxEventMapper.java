package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Translates one type of domain event of a microservice into rows of the outbox. Each microservice
 * that publishes events defines one mapper per event, as a bean, and the outbox publisher chooses it by
 * the type of the event it publishes.
 *
 * @param <E> type of the domain event it translates
 */
public interface OutboxEventMapper<E extends DomainEvent> {

	/** The type of the domain event it translates, by which the publisher chooses it. */
	Class<E> eventType();

	/** The row of the outbox that publishes the given domain event. */
	OutboxEventEntity toOutboxEvent(E event);

}

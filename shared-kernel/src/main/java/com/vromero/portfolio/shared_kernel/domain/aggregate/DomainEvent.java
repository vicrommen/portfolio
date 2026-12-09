package com.vromero.portfolio.shared_kernel.domain.aggregate;

import java.time.Instant;

/**
 * Something that happened in the domain, emitted by an aggregate when its state changes.
 * <p>
 * Each event declares its own data: this interface only types them and provides what every event
 * has. Domain events are made of value objects and are never published as they are: infrastructure
 * maps them to integration events with their own schema.
 */
public interface DomainEvent {

	/** Moment the change happened: the moment the aggregate was updated. */
	Instant occurredAt();

}

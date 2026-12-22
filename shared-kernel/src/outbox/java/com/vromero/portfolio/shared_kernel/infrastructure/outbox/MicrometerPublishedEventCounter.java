package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Counts the events published through the outbox with the Micrometer counter {@value #NAME}, tagged with
 * the simple name of the domain event ({@code event}, for example {@code OrderPlaced}): a closed set,
 * defined by the code of the microservice.
 * <p>
 * An event is counted only once the transaction that stores it is committed, so the events of a use case
 * that is rolled back, which are never published, are not counted. The publisher always runs in a
 * transaction, so there is always one to wait for.
 */
class MicrometerPublishedEventCounter implements OutboxPublisherObserver {

	static final String NAME = "outbox.events";

	private final MeterRegistry meterRegistry;

	MicrometerPublishedEventCounter(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	@Override
	public void published(DomainEvent event) {
		Counter counter = Counter.builder(NAME)
				.description("Events published through the outbox, once their transaction is committed")
				.tag("event", event.getClass().getSimpleName())
				.register(meterRegistry);
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {
				counter.increment();
			}

		});
	}

}

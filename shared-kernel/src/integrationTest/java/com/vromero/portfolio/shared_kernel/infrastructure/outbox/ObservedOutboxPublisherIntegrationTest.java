package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

@Import(ObservedOutboxPublisherIntegrationTest.Observers.class)
class ObservedOutboxPublisherIntegrationTest extends AbstractIntegrationTest {

	/** An event of a sample aggregate, with a mapper. */
	record SampleCreated(UUID sampleId, Instant occurredAt) implements DomainEvent {
	}

	/** An event without a mapper, which the adapter rejects. */
	record SampleDeleted(UUID sampleId, Instant occurredAt) implements DomainEvent {
	}

	@TestConfiguration
	static class Observers {

		@Bean
		OutboxEventMapper<SampleCreated> sampleCreatedMapper() {
			return new OutboxEventMapper<>() {

				@Override
				public Class<SampleCreated> eventType() {
					return SampleCreated.class;
				}

				@Override
				public OutboxEventEntity toOutboxEvent(SampleCreated event) {
					return new OutboxEventEntity("sample", event.sampleId(), "sample.created.v1",
							"{\"sampleId\": \"" + event.sampleId() + "\"}", event.occurredAt());
				}

			};
		}

		/** An observer of a microservice, which keeps the events it is notified of. */
		@Bean
		RecordingObserver recordingObserver() {
			return new RecordingObserver();
		}

	}

	/** Keeps the events it is notified of. */
	static class RecordingObserver implements OutboxPublisherObserver {

		private final List<DomainEvent> published = new CopyOnWriteArrayList<>();

		@Override
		public void published(DomainEvent event) {
			published.add(event);
		}

	}

	@Autowired
	private OutboxPublisher outboxPublisher;

	@Autowired
	private RecordingObserver observer;

	@Autowired
	private TransactionTemplate transaction;

	@Test
	void notifiesTheObserversOfAPublishedEvent() {
		// Given an event of a sample aggregate
		SampleCreated event = new SampleCreated(Uuid.generate(), now());

		// When it is published in a transaction
		transaction.executeWithoutResult(status -> outboxPublisher.publish(event));

		// Then the observers of the outbox are notified of it
		assertThat(observer.published).contains(event);
	}

	@Test
	void doesNotNotifyAnEventThatTheAdapterRejects() {
		// Given an event that no mapper translates, which the adapter rejects
		SampleDeleted event = new SampleDeleted(Uuid.generate(), now());

		// When it is published in a transaction
		// Then it is rejected, and the observers are not notified of it
		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> outboxPublisher.publish(event)))
				.isInstanceOf(IllegalStateException.class);
		assertThat(observer.published).doesNotContain(event);
	}

	/** The current moment, with the precision of the database (ADR-0040). */
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

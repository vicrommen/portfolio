package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

@Import(MicrometerPublishedEventCounterIntegrationTest.Metrics.class)
class MicrometerPublishedEventCounterIntegrationTest extends AbstractIntegrationTest {

	/** An event of a sample aggregate, with a mapper. */
	record SampleRenamed(UUID sampleId, Instant occurredAt) implements DomainEvent {
	}

	@TestConfiguration
	static class Metrics {

		/** The registry of a microservice with Micrometer, where the events are counted. */
		@Bean
		MeterRegistry meterRegistry() {
			return new SimpleMeterRegistry();
		}

		@Bean
		OutboxEventMapper<SampleRenamed> sampleRenamedMapper() {
			return new OutboxEventMapper<>() {

				@Override
				public Class<SampleRenamed> eventType() {
					return SampleRenamed.class;
				}

				@Override
				public OutboxEventEntity toOutboxEvent(SampleRenamed event) {
					return new OutboxEventEntity("sample", event.sampleId(), "sample.renamed.v1",
							"{\"sampleId\": \"" + event.sampleId() + "\"}", event.occurredAt());
				}

			};
		}

	}

	@Autowired
	private OutboxPublisher outboxPublisher;

	@Autowired
	private MeterRegistry meterRegistry;

	@Autowired
	private TransactionTemplate transaction;

	@Test
	void countsTheEventByItsNameOnceItsTransactionIsCommitted() {
		// Given the events of a type already counted
		double before = counted();

		// When an event of that type is published in a transaction that is committed
		transaction.executeWithoutResult(status -> outboxPublisher.publish(new SampleRenamed(Uuid.generate(), now())));

		// Then it is counted once, by the name of the domain event
		assertThat(counted()).isEqualTo(before + 1);
	}

	@Test
	void doesNotCountAnEventWhoseTransactionIsRolledBack() {
		// Given the events of a type already counted
		double before = counted();

		// When an event of that type is published in a transaction that is rolled back
		transaction.executeWithoutResult(status -> {
			outboxPublisher.publish(new SampleRenamed(Uuid.generate(), now()));
			status.setRollbackOnly();
		});

		// Then it is not counted, since it is never published
		assertThat(counted()).isEqualTo(before);
	}

	/** The events of the sample counted so far. */
	private double counted() {
		Counter counter = meterRegistry.find("outbox.events").tag("event", "SampleRenamed").counter();
		return counter == null ? 0 : counter.count();
	}

	/** The current moment, with the precision of the database (ADR-0040). */
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

import com.vromero.portfolio.shared_kernel.AbstractIntegrationTest;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;

@Import(PostgreSqlEventPublisherIntegrationTest.Mappers.class)
class PostgreSqlEventPublisherIntegrationTest extends AbstractIntegrationTest {

	/** An event of a sample aggregate, with a mapper. */
	record SampleCreated(UUID sampleId, Instant occurredAt) implements DomainEvent {
	}

	/** Another event of the same aggregate, with its own mapper. */
	record SampleRenamed(UUID sampleId, String name, Instant occurredAt) implements DomainEvent {
	}

	/** An event without a mapper. */
	record SampleDeleted(UUID sampleId, Instant occurredAt) implements DomainEvent {
	}

	@TestConfiguration
	static class Mappers {

		@Bean
		OutboxEventMapper<SampleCreated> sampleCreatedMapper() {
			return mapper(SampleCreated.class, event -> new OutboxEventEntity("sample", event.sampleId(),
					"sample.created.v1", "{\"sampleId\": \"" + event.sampleId() + "\"}", event.occurredAt()));
		}

		@Bean
		OutboxEventMapper<SampleRenamed> sampleRenamedMapper() {
			return mapper(SampleRenamed.class, event -> new OutboxEventEntity("sample", event.sampleId(),
					"sample.renamed.v1", "{\"name\": \"" + event.name() + "\"}", event.occurredAt()));
		}

	}

	@Autowired
	private EventPublisher eventPublisher;

	@Autowired
	private OutboxEventJpaRepository outboxEventJpaRepository;

	@Autowired
	private TransactionTemplate transaction;

	@Test
	void storesTheEventAsItsMapperTranslatesIt() {
		// Given an event of a sample aggregate
		SampleCreated event = new SampleCreated(Uuid.generate(), now());

		// When it is published in a transaction
		transaction.executeWithoutResult(status -> eventPublisher.publish(event));

		// Then the row its mapper translated it into is stored, with a version 4 id
		List<OutboxEventEntity> stored = storedFor(event.sampleId());
		assertThat(stored).hasSize(1);
		OutboxEventEntity row = stored.getFirst();
		assertThat(row.getId().version()).isEqualTo(4);
		assertThat(row.getAggregateType()).isEqualTo("sample");
		assertThat(row.getAggregateId()).isEqualTo(event.sampleId());
		assertThat(row.getType()).isEqualTo("sample.created.v1");
		assertThat(row.getPayload()).isEqualTo("{\"sampleId\": \"" + event.sampleId() + "\"}");
		assertThat(row.getOccurredAt()).isEqualTo(event.occurredAt());
	}

	@Test
	void storesSeveralEventsEachAsTheMapperOfItsTypeTranslatesIt() {
		// Given two events of different types of the same aggregate
		UUID sampleId = Uuid.generate();
		SampleCreated created = new SampleCreated(sampleId, now());
		SampleRenamed renamed = new SampleRenamed(sampleId, "renamed", now());

		// When both are published at once in a transaction
		transaction.executeWithoutResult(status -> eventPublisher.publishAll(List.of(created, renamed)));

		// Then each is stored as the mapper of its type translates it
		assertThat(storedFor(sampleId)).extracting(OutboxEventEntity::getType)
				.containsExactlyInAnyOrder("sample.created.v1", "sample.renamed.v1");
	}

	@Test
	void storesTheTraceContextOfTheSpanThatPublishesIt() {
		// Given an event published inside a span of a trace with vendor data
		SampleCreated event = new SampleCreated(Uuid.generate(), now());
		SpanContext span = SpanContext.create("4bf92f3577b34da6a3ce929d0e0e4736", "00f067aa0ba902b7",
				TraceFlags.getSampled(), TraceState.builder().put("vendor", "value").build());

		// When it is published in a transaction, inside that span
		try (Scope scope = Context.root().with(Span.wrap(span)).makeCurrent()) {
			transaction.executeWithoutResult(status -> eventPublisher.publish(event));
		}

		// Then the row carries the trace context of the span, as the W3C Trace Context headers
		OutboxEventEntity row = storedFor(event.sampleId()).getFirst();
		assertThat(row.getTraceParent()).isEqualTo("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
		assertThat(row.getTraceState()).isEqualTo("vendor=value");
	}

	@Test
	void storesNoTraceStateWhenTheTraceHasNoVendorData() {
		// Given an event published inside a span of a trace without vendor data, the usual case
		SampleCreated event = new SampleCreated(Uuid.generate(), now());
		SpanContext span = SpanContext.create("4bf92f3577b34da6a3ce929d0e0e4736", "00f067aa0ba902b7",
				TraceFlags.getSampled(), TraceState.getDefault());

		// When it is published in a transaction, inside that span
		try (Scope scope = Context.root().with(Span.wrap(span)).makeCurrent()) {
			transaction.executeWithoutResult(status -> eventPublisher.publish(event));
		}

		// Then the row carries its traceparent, and no tracestate
		OutboxEventEntity row = storedFor(event.sampleId()).getFirst();
		assertThat(row.getTraceParent()).isEqualTo("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
		assertThat(row.getTraceState()).isNull();
	}

	@Test
	void storesNoTraceContextOutsideATrace() {
		// Given an event published outside any trace
		SampleCreated event = new SampleCreated(Uuid.generate(), now());

		// When it is published in a transaction
		transaction.executeWithoutResult(status -> eventPublisher.publish(event));

		// Then the row carries no trace context
		OutboxEventEntity row = storedFor(event.sampleId()).getFirst();
		assertThat(row.getTraceParent()).isNull();
		assertThat(row.getTraceState()).isNull();
	}

	@Test
	void rejectsAnEventWithoutAMapper() {
		// Given an event that no mapper translates
		SampleDeleted event = new SampleDeleted(Uuid.generate(), now());

		// When it is published in a transaction
		// Then it is rejected as a programming error, naming the event, and nothing is stored
		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> eventPublisher.publish(event)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("No outbox event mapper translates " + SampleDeleted.class.getName());
		assertThat(storedFor(event.sampleId())).isEmpty();
	}

	@Test
	void storesNoEventWhenOneHasNoMapper() {
		// Given an event with a mapper, and another one that no mapper translates
		SampleCreated created = new SampleCreated(Uuid.generate(), now());
		SampleDeleted deleted = new SampleDeleted(Uuid.generate(), now());

		// When both are published at once in a transaction
		// Then they are rejected, and none is stored
		assertThatThrownBy(() -> transaction
				.executeWithoutResult(status -> eventPublisher.publishAll(List.of(created, deleted))))
				.isInstanceOf(IllegalStateException.class);
		assertThat(storedFor(created.sampleId())).isEmpty();
	}

	@Test
	void rejectsSeveralEventsPublishedOutsideATransaction() {
		// Given an event
		SampleCreated event = new SampleCreated(Uuid.generate(), now());

		// When it is published in a list without a transaction
		// Then it is rejected, as when it is published alone, and nothing is stored
		assertThatThrownBy(() -> eventPublisher.publishAll(List.of(event)))
				.isInstanceOf(IllegalTransactionStateException.class);
		assertThat(storedFor(event.sampleId())).isEmpty();
	}

	@Test
	void rejectsAnEventPublishedOutsideATransaction() {
		// Given an event
		SampleCreated event = new SampleCreated(Uuid.generate(), now());

		// When it is published without a transaction
		// Then it is rejected, since it must be stored with the change that emitted it, and nothing is stored
		assertThatThrownBy(() -> eventPublisher.publish(event)).isInstanceOf(IllegalTransactionStateException.class);
		assertThat(storedFor(event.sampleId())).isEmpty();
	}

	@Test
	void rejectsTwoMappersOfTheSameEvent() {
		// Given two mappers of the same event
		List<OutboxEventMapper<?>> mappers = List.of(new Mappers().sampleCreatedMapper(),
				new Mappers().sampleCreatedMapper());

		// When a publisher is created with them
		// Then it is rejected, naming the event
		assertThatThrownBy(() -> new PostgreSqlEventPublisher(mappers, outboxEventJpaRepository,
				TraceContextSource.NONE))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageStartingWith("Two outbox event mappers translate " + SampleCreated.class.getName());
	}

	/** The rows stored in the outbox for the given aggregate. */
	private List<OutboxEventEntity> storedFor(UUID aggregateId) {
		return outboxEventJpaRepository.findAll().stream()
				.filter(event -> event.getAggregateId().equals(aggregateId))
				.toList();
	}

	/** The current moment, with the precision of the database (ADR-0040). */
	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/** A mapper of the given event, with the given translation. */
	private static <E extends DomainEvent> OutboxEventMapper<E> mapper(Class<E> eventType,
			java.util.function.Function<E, OutboxEventEntity> translation) {
		return new OutboxEventMapper<>() {

			@Override
			public Class<E> eventType() {
				return eventType;
			}

			@Override
			public OutboxEventEntity toOutboxEvent(E event) {
				return translation.apply(event);
			}

		};
	}

}

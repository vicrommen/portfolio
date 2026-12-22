package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.Map;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;

/**
 * PostgreSQL (JPA) adapter of the {@link OutboxPublisher} port: translates each domain event with the
 * {@link OutboxEventMapper} of its type and stores it in the {@code outbox_events} table, with the trace
 * context of the use case that publishes it.
 */
class PostgreSqlOutboxPublisher implements OutboxPublisher {

	/** Collects the mappers by the type of event they translate, rejecting two mappers of the same type. */
	private static final Collector<OutboxEventMapper<?>, ?, Map<Class<?>, OutboxEventMapper<?>>> BY_EVENT_TYPE =
			Collectors.toUnmodifiableMap(OutboxEventMapper::eventType, mapper -> mapper, (first, second) -> {
				throw new IllegalStateException("Two outbox event mappers translate " + first.eventType().getName()
						+ ": " + first.getClass().getName() + " and " + second.getClass().getName());
			});

	private final Map<Class<?>, OutboxEventMapper<?>> mappersByEventType;
	private final OutboxEventJpaRepository outboxEventJpaRepository;
	private final TraceContextSource traceContextSource;

	/**
	 * @throws IllegalStateException if two mappers translate the same type of event
	 */
	PostgreSqlOutboxPublisher(List<OutboxEventMapper<?>> mappers, OutboxEventJpaRepository outboxEventJpaRepository,
			TraceContextSource traceContextSource) {
		this.mappersByEventType = mappers.stream().collect(BY_EVENT_TYPE);
		this.outboxEventJpaRepository = outboxEventJpaRepository;
		this.traceContextSource = traceContextSource;
	}

	/**
	 * Stores the event in the transaction of the caller, together with the change of the aggregate that
	 * emitted it: it never opens a transaction of its own.
	 *
	 * @throws IllegalStateException if no mapper translates the type of the event
	 * @throws org.springframework.transaction.IllegalTransactionStateException if there is no transaction
	 */
	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void publish(DomainEvent event) {
		OutboxEventEntity outboxEvent = mapperOf(event).toOutboxEvent(event);
		outboxEvent.setTraceContext(traceContextSource.current());
		outboxEventJpaRepository.save(outboxEvent);
	}

	@SuppressWarnings("unchecked")
	private OutboxEventMapper<DomainEvent> mapperOf(DomainEvent event) {
		OutboxEventMapper<?> mapper = mappersByEventType.get(event.getClass());
		if (mapper == null) {
			throw new IllegalStateException("No outbox event mapper translates " + event.getClass().getName());
		}
		// Safe: the mapper was registered under the type of this event.
		return (OutboxEventMapper<DomainEvent>) mapper;
	}

}

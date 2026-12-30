package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.infrastructure.outbox.EventPublisherObserver;
import com.vromero.portfolio.shared_kernel.infrastructure.outbox.ObservedEventPublisher;

/**
 * Outbox of a microservice that requires the {@code outbox-events} feature of the shared kernel (ADR-0057).
 * <p>
 * Adds the package of the outbox to the packages that Spring Boot scans for JPA entities and Spring
 * Data repositories, next to the package of the application, so the microservice gets
 * {@link OutboxEventEntity} and its repository without scanning the shared kernel. The table is
 * created by the migration of the feature, which each microservice adds to its Flyway locations
 * ({@code classpath:db/shared-kernel/outbox-events}).
 * <p>
 * Provides the {@link EventPublisher} once the microservice defines its {@link OutboxEventMapper}s, one
 * per type of event. When the microservice has the OpenTelemetry API (for example, with the
 * OpenTelemetry starter of Spring Boot), each event carries the trace context of the use case that
 * stored it; otherwise, events are stored without it.
 * <p>
 * The publisher is decorated by {@link ObservedEventPublisher}, which notifies every
 * {@link EventPublisherObserver} of the context, such as the counter of the events published.
 */
@AutoConfiguration
@AutoConfigurationPackage(basePackageClasses = OutboxEventEntity.class)
public class OutboxEventsAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(OutboxEventMapper.class)
	EventPublisher eventPublisher(List<OutboxEventMapper<?>> outboxEventMappers,
			OutboxEventJpaRepository outboxEventJpaRepository, ObjectProvider<TraceContextSource> traceContextSource,
			ObjectProvider<EventPublisherObserver> observers) {
		return new ObservedEventPublisher(
				new PostgreSqlEventPublisher(outboxEventMappers, outboxEventJpaRepository,
						traceContextSource.getIfAvailable(() -> TraceContextSource.NONE)),
				observers.orderedStream().toList());
	}

	/** The trace context of the current OpenTelemetry span, when the microservice has the OpenTelemetry API. */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator")
	static class OpenTelemetryTraceContext {

		@Bean
		@ConditionalOnMissingBean
		TraceContextSource traceContextSource() {
			return new W3cTraceContextSource();
		}

	}

}

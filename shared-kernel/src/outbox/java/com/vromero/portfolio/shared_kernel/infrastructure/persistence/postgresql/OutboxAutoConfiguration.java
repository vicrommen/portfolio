package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;

/**
 * Outbox of a microservice that requires the {@code outbox} feature of the shared kernel (ADR-0057).
 * <p>
 * Adds the package of the outbox to the packages that Spring Boot scans for JPA entities and Spring
 * Data repositories, next to the package of the application, so the microservice gets
 * {@link OutboxEventEntity} and its repository without scanning the shared kernel. The table is
 * created by the migration of the feature, which each microservice adds to its Flyway locations
 * ({@code classpath:db/shared-kernel/outbox}).
 * <p>
 * Provides the {@link OutboxPublisher} once the microservice defines its {@link OutboxEventMapper}s, one
 * per type of event.
 */
@AutoConfiguration
@AutoConfigurationPackage(basePackageClasses = OutboxEventEntity.class)
public class OutboxAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(OutboxEventMapper.class)
	OutboxPublisher outboxPublisher(List<OutboxEventMapper<?>> outboxEventMappers,
			OutboxEventJpaRepository outboxEventJpaRepository) {
		return new PostgreSqlOutboxPublisher(outboxEventMappers, outboxEventJpaRepository);
	}

}

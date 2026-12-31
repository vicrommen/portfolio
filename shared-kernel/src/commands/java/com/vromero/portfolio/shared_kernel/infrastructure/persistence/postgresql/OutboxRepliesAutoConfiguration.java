package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Clock;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import tools.jackson.databind.json.JsonMapper;

import com.vromero.portfolio.shared_kernel.application.command.ReplyPublisher;

/**
 * Outbox of the replies of a microservice that requires the {@code commands} feature of the shared kernel
 * (ADR-0057).
 * <p>
 * Registers the package of its entity and its repository, as {@link OutboxEventsAutoConfiguration} does. The table
 * is created by the migration of the feature, which each microservice adds to its Flyway locations
 * ({@code classpath:db/shared-kernel/commands}).
 */
@AutoConfiguration(after = OutboxEventsAutoConfiguration.class)
@AutoConfigurationPackage(basePackageClasses = OutboxReplyEntity.class)
public class OutboxRepliesAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	ReplyPublisher replyPublisher(OutboxReplyJpaRepository outboxReplyJpaRepository, JsonMapper jsonMapper,
			Clock clock, ObjectProvider<TraceContextSource> traceContextSource) {
		return new PostgreSqlReplyPublisher(new OutboxReplyMapper(jsonMapper), outboxReplyJpaRepository, clock,
				traceContextSource.getIfAvailable(() -> TraceContextSource.NONE));
	}

}

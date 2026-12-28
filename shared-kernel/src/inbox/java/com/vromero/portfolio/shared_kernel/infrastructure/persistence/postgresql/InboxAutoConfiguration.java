package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;

/**
 * Inbox of a microservice that requires the {@code inbox} feature of the shared kernel (ADR-0057).
 * <p>
 * Adds the package of the inbox to the packages that Spring Boot scans for JPA entities and Spring Data
 * repositories, next to the package of the application, so the microservice gets
 * {@link InboxMessageEntity} and its repository without scanning the shared kernel. The table is created
 * by the migration of the feature, which each microservice adds to its Flyway locations
 * ({@code classpath:db/shared-kernel/inbox}).
 * <p>
 * The {@link Clock} is the one of the microservice, provided by the {@code spring} feature (ADR-0032).
 */
@AutoConfiguration
@AutoConfigurationPackage(basePackageClasses = InboxMessageEntity.class)
public class InboxAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	Inbox inbox(InboxMessageJpaRepository inboxMessageJpaRepository, Clock clock) {
		return new PostgreSqlInbox(inboxMessageJpaRepository, clock);
	}

}

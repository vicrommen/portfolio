package com.vromero.portfolio.shared_kernel.infrastructure.time;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Provides the clock that the application layer passes to the domain (ADR-0032): the system clock,
 * in UTC. Loaded by every microservice that requires the {@code spring} feature of the shared
 * kernel; a microservice can still declare its own clock, which takes precedence.
 */
@AutoConfiguration
public class ClockAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	Clock clock() {
		return Clock.systemUTC();
	}

}

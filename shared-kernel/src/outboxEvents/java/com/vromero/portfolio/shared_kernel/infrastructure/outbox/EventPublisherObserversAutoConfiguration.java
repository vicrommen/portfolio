package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * The observers of the outbox that the shared kernel provides: the counter of the events published,
 * when the microservice has Micrometer and a meter registry (for example, with its Actuator).
 */
@AutoConfiguration(afterName = "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration")
@ConditionalOnClass(name = "io.micrometer.core.instrument.MeterRegistry")
public class EventPublisherObserversAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(MeterRegistry.class)
	MicrometerPublishedEventCounter micrometerPublishedEventCounter(MeterRegistry meterRegistry) {
		return new MicrometerPublishedEventCounter(meterRegistry);
	}

}

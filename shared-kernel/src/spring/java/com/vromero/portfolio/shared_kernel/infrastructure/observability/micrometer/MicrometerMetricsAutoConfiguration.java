package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import io.micrometer.core.instrument.MeterRegistry;

import com.vromero.portfolio.shared_kernel.application.metrics.Metrics;

/**
 * Provides the {@link Metrics} port of the use cases to every microservice that requires the
 * {@code spring} feature of the shared kernel and has Micrometer and a meter registry (for example, with
 * its Actuator), stored with {@link MicrometerMetrics}. The adapter can be replaced by one of the
 * microservice.
 */
@AutoConfiguration(afterName = "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration")
@ConditionalOnClass(name = "io.micrometer.core.instrument.MeterRegistry")
public class MicrometerMetricsAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(MeterRegistry.class)
	Metrics metrics(MeterRegistry meterRegistry) {
		return new MicrometerMetrics(meterRegistry);
	}

}

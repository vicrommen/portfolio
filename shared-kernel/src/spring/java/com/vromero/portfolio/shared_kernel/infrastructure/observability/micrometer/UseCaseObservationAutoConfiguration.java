package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import io.micrometer.observation.ObservationRegistry;

/**
 * Observes the use cases of every microservice that requires the {@code spring} feature of the shared
 * kernel, without any code in its application services: a timer and a span per use case
 * ({@link UseCaseObservationAspect}).
 * <p>
 * Applies only to the microservices that have AspectJ ({@code spring-boot-starter-aspectj}) and the
 * observation registry of Spring Boot (for example, with its Actuator). The aspect can be replaced by one
 * of the microservice.
 */
@AutoConfiguration(afterName = "org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration")
@ConditionalOnClass(name = { "org.aspectj.weaver.Advice", "io.micrometer.observation.ObservationRegistry" })
public class UseCaseObservationAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(ObservationRegistry.class)
	UseCaseObservationAspect useCaseObservationAspect(ObservationRegistry observationRegistry) {
		return new UseCaseObservationAspect(observationRegistry);
	}

}

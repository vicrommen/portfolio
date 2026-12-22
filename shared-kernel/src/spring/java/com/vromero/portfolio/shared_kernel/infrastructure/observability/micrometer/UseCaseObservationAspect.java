package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;

/**
 * Observes every use case of the microservice: each call to a public method of an application service
 * (a {@code @Service} of an {@code application} package, ADR-0042) is an {@link Observation} named
 * {@value #OBSERVATION_NAME}, tagged with the name of the use case ({@value #USE_CASE_KEY}, the simple
 * name of its class). From it, Micrometer records a timer of the use case, with its outcome in the
 * {@code error} tag ({@code none} or the simple name of the exception), and a span named after the use
 * case, between the span of the request and those of its adapters.
 * <p>
 * It runs before any other advice, so the observation includes the transaction of the use case and its
 * commit: a use case that fails while committing is recorded with its error.
 */
@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE)
class UseCaseObservationAspect {

	static final String OBSERVATION_NAME = "use.case";
	static final String USE_CASE_KEY = "use.case.name";

	private final ObservationRegistry observationRegistry;

	UseCaseObservationAspect(ObservationRegistry observationRegistry) {
		this.observationRegistry = observationRegistry;
	}

	@Around("within(@org.springframework.stereotype.Service *) && within(*..application..*) && execution(public * *(..))")
	Object observe(ProceedingJoinPoint call) throws Throwable {
		String useCase = AopUtils.getTargetClass(call.getTarget()).getSimpleName();
		return Observation.createNotStarted(OBSERVATION_NAME, observationRegistry)
				.contextualName(useCase)
				.lowCardinalityKeyValue(USE_CASE_KEY, useCase)
				.observeChecked((Observation.CheckedCallable<Object, Throwable>) call::proceed);
	}

}

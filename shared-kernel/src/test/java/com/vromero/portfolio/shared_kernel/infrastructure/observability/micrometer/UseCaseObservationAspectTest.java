package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer;

import static io.micrometer.observation.tck.TestObservationRegistryAssert.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import io.micrometer.observation.tck.TestObservationRegistry;

import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;
import com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer.sample.application.PlaceSample;
import com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer.sample.application.ProcessRepeatedSample;
import com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer.sample.infrastructure.SampleClient;

class UseCaseObservationAspectTest {

	private final TestObservationRegistry observationRegistry = TestObservationRegistry.create();

	@Test
	void observesACallToAUseCaseNamedAfterIt() {
		// Given a use case, an application service of a microservice
		PlaceSample placeSample = observed(new PlaceSample());

		// When it is called
		placeSample.place("sample");

		// Then the call is observed as a use case, tagged and named after its class, without error
		assertThat(observationRegistry)
				.hasNumberOfObservationsWithNameEqualTo("use.case", 1)
				.hasObservationWithNameEqualTo("use.case")
				.that()
				.hasContextualNameEqualTo("PlaceSample")
				.hasLowCardinalityKeyValue("use.case.name", "PlaceSample")
				.hasBeenStarted()
				.hasBeenStopped()
				.doesNotHaveError();
	}

	@Test
	void recordsTheErrorOfAFailedUseCase() {
		// Given a use case
		PlaceSample placeSample = observed(new PlaceSample());

		// When it is called with an input it rejects
		// Then the exception reaches the caller unchanged, and the observation records it as its error
		assertThatThrownBy(() -> placeSample.place(null)).isInstanceOf(IllegalArgumentException.class)
				.hasMessage("name must not be null");
		assertThat(observationRegistry)
				.hasObservationWithNameEqualTo("use.case")
				.that()
				.hasBeenStopped()
				.assertThatError()
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void doesNotRecordARepeatedMessageAsAnError() {
		// Given a use case that receives a message already processed
		ProcessRepeatedSample processRepeatedSample = observed(new ProcessRepeatedSample());

		// When it is called
		// Then the exception reaches the caller, and the call is observed without error
		assertThatThrownBy(() -> processRepeatedSample.process(UUID.randomUUID()))
				.isInstanceOf(MessageAlreadyProcessedException.class);
		assertThat(observationRegistry)
				.hasObservationWithNameEqualTo("use.case")
				.that()
				.hasBeenStopped()
				.doesNotHaveError();
	}

	@Test
	void doesNotObserveAServiceOutsideTheApplicationLayer() {
		// Given a service of the infrastructure of a microservice, which is not a use case
		SampleClient sampleClient = observed(new SampleClient());

		// When it is called
		sampleClient.call();

		// Then nothing is observed
		assertThat(observationRegistry).doesNotHaveAnyObservation();
	}

	/** The given service with the aspect applied, as Spring applies it to its beans. */
	private <T> T observed(T service) {
		AspectJProxyFactory proxy = new AspectJProxyFactory(service);
		proxy.setProxyTargetClass(true);
		proxy.addAspect(new UseCaseObservationAspect(observationRegistry));
		return proxy.getProxy();
	}

}

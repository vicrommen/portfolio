package com.vromero.portfolio.shared_kernel.sample.application;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.sample.SampleRenamed;

/**
 * Sample use case that publishes an event, written like those of a microservice: a {@code @Service} of
 * an {@code application} package. It lives outside the package of the test application, so only the tests
 * that import it have it.
 */
@Service
public class RenameSample {

	private final EventPublisher eventPublisher;
	private final Clock clock;

	public RenameSample(EventPublisher eventPublisher, Clock clock) {
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	/** @throws IllegalArgumentException if there is no name */
	@Transactional
	public void rename(UUID sampleId, String name) {
		if (name == null) {
			throw new IllegalArgumentException("name must not be null");
		}
		eventPublisher.publish(new SampleRenamed(sampleId, clock.instant()));
	}

}

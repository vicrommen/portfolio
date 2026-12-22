package com.vromero.portfolio.shared_kernel.utils.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Reads the counter of the events published through the outbox ({@code outbox.events}) that the
 * observer of the {@code outbox} feature of the shared kernel records, for the tests that check that a use case counts
 * the event it publishes.
 * <p>
 * A bean of the tests only: a test suite registers it with
 * {@code @Import(PublishedEventMetricsReader.class)} and injects it. The registry is shared by every test
 * of the suite, so a test reads the count before its request and compares it with the one after it.
 */
public final class PublishedEventMetricsReader {

	private final MeterRegistry meterRegistry;

	PublishedEventMetricsReader(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	/** The domain events of the given name (for example, {@code OrderPlaced}) counted so far. */
	public double counted(String event) {
		Counter counter = meterRegistry.find("outbox.events").tag("event", event).counter();
		return counter == null ? 0 : counter.count();
	}

}

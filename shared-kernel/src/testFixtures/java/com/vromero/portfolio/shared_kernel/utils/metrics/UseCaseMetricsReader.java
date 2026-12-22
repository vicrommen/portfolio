package com.vromero.portfolio.shared_kernel.utils.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

/**
 * Reads the timer of the use cases ({@code use.case}) that the {@code spring} feature of the shared kernel
 * records, for the tests that check that a use case is recorded with its outcome.
 * <p>
 * A bean of the tests only: a test suite registers it with {@code @Import(UseCaseMetricsReader.class)}
 * and injects it. The registry is shared by every test of the suite, so a test reads the executions
 * before its request and compares them with those after it.
 */
public final class UseCaseMetricsReader {

	private final MeterRegistry meterRegistry;

	UseCaseMetricsReader(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	/** The executions of the given use case (for example, {@code PlaceOrder}) that ended without error. */
	public long succeeded(String useCase) {
		return executions(useCase, "none");
	}

	/**
	 * The executions of the given use case that failed with the given exception, by its simple name (for
	 * example, {@code OrderNotFoundException}).
	 */
	public long failedWith(String useCase, String exception) {
		return executions(useCase, exception);
	}

	private long executions(String useCase, String error) {
		Timer timer = meterRegistry.find("use.case").tag("use.case.name", useCase).tag("error", error).timer();
		return timer == null ? 0 : timer.count();
	}

}

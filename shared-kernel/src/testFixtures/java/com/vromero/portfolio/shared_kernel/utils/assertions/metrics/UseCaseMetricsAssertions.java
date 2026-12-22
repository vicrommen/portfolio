package com.vromero.portfolio.shared_kernel.utils.assertions.metrics;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reusable assertions for the executions of the use cases, read with
 * {@link com.vromero.portfolio.shared_kernel.utils.metrics.UseCaseMetricsReader}.
 */
public final class UseCaseMetricsAssertions {

	private UseCaseMetricsAssertions() {
	}

	/** The request was recorded once as an execution of its use case, with the outcome read. */
	public static void assertRecordedOnce(long executionsBefore, long executionsAfter) {
		assertThat(executionsAfter).as("executions of the use case").isEqualTo(executionsBefore + 1);
	}

}

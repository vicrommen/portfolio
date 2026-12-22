package com.vromero.portfolio.shared_kernel.utils.assertions.metrics;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reusable assertions for the events counted by the outbox, read with
 * {@link com.vromero.portfolio.shared_kernel.utils.metrics.PublishedEventMetricsReader}.
 */
public final class PublishedEventMetricsAssertions {

	private PublishedEventMetricsAssertions() {
	}

	/** The request counted one more event of the type read. */
	public static void assertCountedOnce(double countedBefore, double countedAfter) {
		assertThat(countedAfter).as("events counted").isEqualTo(countedBefore + 1);
	}

	/** The request counted no event of the type read, as an operation that left its aggregate unchanged. */
	public static void assertNothingCounted(double countedBefore, double countedAfter) {
		assertThat(countedAfter).as("events counted").isEqualTo(countedBefore);
	}

}

package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer;

import java.util.Map;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;

import com.vromero.portfolio.shared_kernel.application.metrics.Metrics;

/**
 * Micrometer adapter of the {@link Metrics} port: a counter or a distribution summary per name and tags.
 * <p>
 * Inside a transaction, the metrics are recorded once it is committed, and never if it is rolled back;
 * without a transaction, at once.
 */
class MicrometerMetrics implements Metrics {

	private final MeterRegistry meterRegistry;

	MicrometerMetrics(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	@Override
	public void increment(String name, double amount, Map<String, String> tags) {
		afterCommit(() -> Counter.builder(name).tags(toTags(tags)).register(meterRegistry).increment(amount));
	}

	@Override
	public void record(String name, double value, Map<String, String> tags) {
		afterCommit(() -> DistributionSummary.builder(name).tags(toTags(tags)).register(meterRegistry).record(value));
	}

	private static Tags toTags(Map<String, String> tags) {
		Tags result = Tags.empty();
		for (Map.Entry<String, String> tag : tags.entrySet()) {
			result = result.and(tag.getKey(), tag.getValue());
		}
		return result;
	}

	/** Runs the given recording once the current transaction is committed, or now without a transaction. */
	private static void afterCommit(Runnable recording) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			recording.run();
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {
				recording.run();
			}

		});
	}

}

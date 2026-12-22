package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class MicrometerMetricsTest {

	private final MeterRegistry meterRegistry = new SimpleMeterRegistry();

	private final MicrometerMetrics metrics = new MicrometerMetrics(meterRegistry);

	@AfterEach
	void endTheTransaction() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void addsTheAmountToTheCounterOfItsNameAndTags() {
		// When a counter is incremented twice
		metrics.increment("sales.units", 2, Map.of("product", "keyboard"));
		metrics.increment("sales.units", 3, Map.of("product", "keyboard"));

		// Then its counter has the sum of both amounts
		assertThat(meterRegistry.find("sales.units").tag("product", "keyboard").counter().count()).isEqualTo(5);
	}

	@Test
	void recordsTheValueInTheDistributionOfItsNameAndTags() {
		// When two values are recorded in a distribution
		metrics.record("sales.amount", 10, Map.of("currency", "EUR"));
		metrics.record("sales.amount", 30, Map.of("currency", "EUR"));

		// Then its distribution has their count, total and maximum
		DistributionSummary amount = meterRegistry.find("sales.amount").tag("currency", "EUR").summary();
		assertThat(amount.count()).isEqualTo(2);
		assertThat(amount.totalAmount()).isEqualTo(40);
		assertThat(amount.max()).isEqualTo(30);
	}

	@Test
	void recordsInATransactionOnlyOnceItIsCommitted() {
		// Given a transaction
		TransactionSynchronizationManager.initSynchronization();

		// When a counter is incremented in it
		metrics.increment("sales.units", 2, Map.of("product", "keyboard"));

		// Then nothing is recorded until it is committed, and the amount is recorded then
		assertThat(meterRegistry.find("sales.units").counter()).isNull();
		TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
		assertThat(meterRegistry.find("sales.units").tag("product", "keyboard").counter().count()).isEqualTo(2);
	}

	@Test
	void recordsNothingWhenTheTransactionIsRolledBack() {
		// Given a transaction
		TransactionSynchronizationManager.initSynchronization();

		// When a counter is incremented in it, and it is rolled back
		metrics.increment("sales.units", 2, Map.of("product", "keyboard"));
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(synchronization -> synchronization.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

		// Then nothing is recorded
		assertThat(meterRegistry.find("sales.units").counter()).isNull();
	}

}

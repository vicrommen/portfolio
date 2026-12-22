package com.vromero.portfolio.shared_kernel.application.metrics;

import java.util.Map;

/**
 * Port to record the metrics that a use case decides on, such as what is sold, without knowing the
 * technology that stores them. The use case chooses the name, the value and the tags of each metric;
 * the adapter stores them.
 * <p>
 * Called in the transaction of the use case: an adapter records the metrics only if the transaction is
 * committed, so a use case that is rolled back records nothing. Tags must have a bounded set of values
 * (for example, a currency or a product of the catalog, not the id of an order): each value is a new
 * time series.
 */
public interface Metrics {

	/** Adds the given amount to the counter of the given name and tags. */
	void increment(String name, double amount, Map<String, String> tags);

	/** Records the given value in the distribution of the given name and tags (its count, total and maximum). */
	void record(String name, double value, Map<String, String> tags);

}

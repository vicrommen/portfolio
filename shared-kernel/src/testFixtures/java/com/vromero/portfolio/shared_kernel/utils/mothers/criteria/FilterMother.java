package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import java.util.List;
import java.util.stream.IntStream;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * Creates filters and their raw parts for tests.
 */
public final class FilterMother {

	private FilterMother() {
	}

	/** A filter on a field equal to a single value. */
	public static Filter equalTo() {
		return Filter.of(field(), FilterOperator.EQ, value());
	}

	/** A filter on a field between two values. */
	public static Filter between() {
		return Filter.of("createdAt", FilterOperator.BETWEEN,
				List.of("2026-01-01T00:00:00Z", "2026-02-01T00:00:00Z"));
	}

	public static String field() {
		return "status";
	}

	public static String value() {
		return "PENDING";
	}

	/** As many distinct values as requested. */
	public static List<String> values(int count) {
		return IntStream.range(0, count).mapToObj(index -> "value-" + index).toList();
	}

}

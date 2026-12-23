package com.vromero.portfolio.inventory_service.utils.mothers.stock.search;

import java.time.Instant;
import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * Creates filters of movement searches for tests, with their values as text.
 */
public final class StockMovementFilterMother {

	private StockMovementFilterMother() {
	}

	/** The change compared with the given units, with the given operator. */
	public static Filter byChanges(FilterOperator operator, List<Integer> units) {
		return Filter.of("change", operator, units.stream().map(String::valueOf).toList());
	}

	/** The creation moment compared with the given instants, with the given operator. */
	public static Filter byCreationMoments(FilterOperator operator, List<Instant> moments) {
		return Filter.of("createdAt", operator, moments.stream().map(Instant::toString).toList());
	}

}

package com.vromero.portfolio.inventory_service.utils.mothers.stock.search;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

/**
 * Creates validated criteria of movement searches for tests: the criteria of {@link CriteriaMother},
 * accepted by the white list of {@link StockMovementSearchableFieldsMother}.
 */
public final class StockMovementValidatedCriteriaMother {

	private StockMovementValidatedCriteriaMother() {
	}

	/** The first page of a search with the given filters and no sorts. */
	public static ValidatedCriteria withFilters(Filter... filters) {
		return CriteriaMother.withFilters(filters).validate(StockMovementSearchableFieldsMother.everyField());
	}

	/** The given page, of the given size, of a search with the given sort and no filters. */
	public static ValidatedCriteria sortedBy(Sort sort, int page, int size) {
		return CriteriaMother.page(page, size, List.of(), List.of(sort))
				.validate(StockMovementSearchableFieldsMother.everyField());
	}

}

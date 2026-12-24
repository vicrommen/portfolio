package com.vromero.portfolio.inventory_service.utils.mothers.stock.search;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * Creates filters of stock searches for tests, with their values as text.
 */
public final class StockFilterMother {

	private StockFilterMother() {
	}

	/** The product compared with the given products, with the given operator. */
	public static Filter byProducts(FilterOperator operator, List<ProductId> productIds) {
		return Filter.of("productId", operator, productIds.stream().map(ProductId::toString).toList());
	}

	/** The product compared with the given UUID, valid or not, with the given operator. */
	public static Filter byProductId(FilterOperator operator, UUID productId) {
		return Filter.of("productId", operator, productId.toString());
	}

	/** The product name compared with the given texts, with the given operator. */
	public static Filter byProductNames(FilterOperator operator, List<String> texts) {
		return Filter.of("productName", operator, texts);
	}

	/** The quantity compared with the given units, with the given operator. */
	public static Filter byQuantities(FilterOperator operator, List<Integer> units) {
		return Filter.of("quantity", operator, units.stream().map(String::valueOf).toList());
	}

	/** The creation moment compared with the given instants, with the given operator. */
	public static Filter byCreationMoments(FilterOperator operator, List<Instant> moments) {
		return Filter.of("createdAt", operator, moments.stream().map(Instant::toString).toList());
	}

	/** The update moment compared with the given instants, with the given operator. */
	public static Filter byUpdateMoments(FilterOperator operator, List<Instant> moments) {
		return Filter.of("updatedAt", operator, moments.stream().map(Instant::toString).toList());
	}

	/** A filter on a part of the stock that cannot be searched. */
	public static Filter byNonSearchableField() {
		return Filter.of("version", FilterOperator.EQ, "0");
	}

}

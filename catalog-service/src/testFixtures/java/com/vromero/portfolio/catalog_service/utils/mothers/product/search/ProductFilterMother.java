package com.vromero.portfolio.catalog_service.utils.mothers.product.search;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * Creates filters of product searches for tests, with their values as text.
 */
public final class ProductFilterMother {

	private ProductFilterMother() {
	}

	/** The id compared with the given ids, with the given operator. */
	public static Filter byIds(FilterOperator operator, List<ProductId> ids) {
		return Filter.of("id", operator, ids.stream().map(ProductId::toString).toList());
	}

	/** The id compared with the given UUID, valid or not, with the given operator. */
	public static Filter byId(FilterOperator operator, UUID id) {
		return Filter.of("id", operator, id.toString());
	}

	/** The name compared with the given texts, with the given operator. */
	public static Filter byNames(FilterOperator operator, List<String> texts) {
		return Filter.of("name", operator, texts);
	}

	/** The description compared with the given text, with the given operator. */
	public static Filter byDescription(FilterOperator operator, String text) {
		return Filter.of("description", operator, text);
	}

	/** The amount of the price compared with the given amounts, with the given operator. */
	public static Filter byPriceAmounts(FilterOperator operator, List<String> amounts) {
		return Filter.of("priceAmount", operator, amounts);
	}

	/** The currency of the price compared with the given codes, with the given operator. */
	public static Filter byPriceCurrencies(FilterOperator operator, List<String> currencies) {
		return Filter.of("priceCurrency", operator, currencies);
	}

	/** The status compared with the given statuses, with the given operator. */
	public static Filter byStatuses(FilterOperator operator, List<ProductStatus> statuses) {
		return Filter.of("status", operator, statuses.stream().map(ProductStatus::name).toList());
	}

	/** The creation moment compared with the given instants, with the given operator. */
	public static Filter byCreationMoments(FilterOperator operator, List<Instant> moments) {
		return Filter.of("createdAt", operator, moments.stream().map(Instant::toString).toList());
	}

	/** The update moment compared with the given instants, with the given operator. */
	public static Filter byUpdateMoments(FilterOperator operator, List<Instant> moments) {
		return Filter.of("updatedAt", operator, moments.stream().map(Instant::toString).toList());
	}

	/** A filter on a part of the product that cannot be searched. */
	public static Filter byNonSearchableField() {
		return Filter.of("version", FilterOperator.EQ, "0");
	}

}

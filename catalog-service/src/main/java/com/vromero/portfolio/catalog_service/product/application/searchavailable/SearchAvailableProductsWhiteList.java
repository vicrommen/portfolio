package com.vromero.portfolio.catalog_service.product.application.searchavailable;

import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.BETWEEN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.CONTAINS;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.EQ;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.IN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LTE;

import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * White list of the fields the {@link SearchAvailableProducts} use case may search (ADR-0062). Any other
 * field, operator or sort is rejected before the read repository is called. The status and the dates of a
 * product are not in it: they are of no concern to a buyer.
 */
final class SearchAvailableProductsWhiteList {

	/** The amounts of a price range are not prices, so they may be zero. */
	private static final SearchableFields INSTANCE = SearchableFields.of(
			SearchableField.filterable("id", ValueParser.uuid(ProductId::of), EQ, IN),
			SearchableField.filterable("name", (name, text) -> ProductName.of(text).value(), EQ, CONTAINS)
					.andSortable().ignoringCase(),
			SearchableField.filterable("description", (name, text) -> Description.of(text).value(), CONTAINS)
					.ignoringCase(),
			SearchableField.filterable("priceAmount", ValueParser.decimal(), EQ, GT, GTE, LT, LTE, BETWEEN)
					.andSortable(),
			SearchableField.filterable("priceCurrency", ValueParser.currency(), EQ, IN));

	private SearchAvailableProductsWhiteList() {
	}

	static SearchableFields instance() {
		return INSTANCE;
	}

}

package com.vromero.portfolio.catalog_service.product.application.search;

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
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.CreatedAt;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * White list of the fields the {@link SearchProducts} use case may search (ADR-0062). Any other field,
 * operator or sort is rejected before the read repository is called.
 */
final class SearchProductsWhiteList {

	/**
	 * The bounds of a creation or update range are not moments of a product, and may be in the future, so
	 * they are validated as restored moments. In the same way, the amounts of a price range are not prices,
	 * so they may be zero.
	 */
	private static final SearchableFields INSTANCE = SearchableFields.of(
			SearchableField.filterable("id", ValueParser.uuid(ProductId::of), EQ, IN),
			SearchableField.filterable("name", (name, text) -> ProductName.of(text).value(), EQ, CONTAINS)
					.andSortable().ignoringCase(),
			SearchableField.filterable("description", (name, text) -> Description.of(text).value(), CONTAINS)
					.ignoringCase(),
			SearchableField.filterable("priceAmount", ValueParser.decimal(), EQ, GT, GTE, LT, LTE, BETWEEN)
					.andSortable(),
			SearchableField.filterable("priceCurrency", ValueParser.currency(), EQ, IN),
			SearchableField.filterable("status", ValueParser.enumeration(ProductStatus.class), EQ, IN),
			SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
					BETWEEN).andSortable(),
			SearchableField.filterable("updatedAt", ValueParser.instant(UpdatedAt::restore), GT, GTE, LT, LTE,
					BETWEEN).andSortable());

	private SearchProductsWhiteList() {
	}

	static SearchableFields instance() {
		return INSTANCE;
	}

}

package com.vromero.portfolio.inventory_service.stock.application.search;

import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.BETWEEN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.CONTAINS;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.EQ;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.IN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LTE;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * White list of the fields the {@link SearchStocks} use case may search (ADR-0062). Any other field,
 * operator or sort is rejected before the read repository is called.
 */
final class SearchStocksWhiteList {

	/**
	 * The bounds of a creation or update range are not moments of a stock, and may be in the future, so
	 * they are validated as restored moments.
	 * <p>
	 * The quantity is the units available, the only ones that clients know.
	 */
	private static final SearchableFields INSTANCE = SearchableFields.of(
			SearchableField.filterable("productId", ValueParser.uuid(ProductId::of), EQ, IN),
			SearchableField.filterable("productName", (name, text) -> ProductName.of(text).value(), EQ, CONTAINS)
					.andSortable().ignoringCase(),
			SearchableField.filterable("quantity", ValueParser.integer(Quantity::of), EQ, GT, GTE, LT, LTE, BETWEEN)
					.andSortable(),
			SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
					BETWEEN).andSortable(),
			SearchableField.filterable("updatedAt", ValueParser.instant(UpdatedAt::restore), GT, GTE, LT, LTE,
					BETWEEN).andSortable());

	private SearchStocksWhiteList() {
	}

	static SearchableFields instance() {
		return INSTANCE;
	}

}

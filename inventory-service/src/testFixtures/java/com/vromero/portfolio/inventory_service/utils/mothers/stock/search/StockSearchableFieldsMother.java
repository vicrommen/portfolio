package com.vromero.portfolio.inventory_service.utils.mothers.stock.search;

import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.BETWEEN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.CONTAINS;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.EQ;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.IN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.NE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.NIN;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * Creates white lists of the fields of a stock for tests, so that adapters can be tested with criteria
 * accepted by a white list, as they receive them.
 */
public final class StockSearchableFieldsMother {

	private StockSearchableFieldsMother() {
	}

	/** Every part of a stock that the read port can search, with every operator that suits it, sortable. */
	public static SearchableFields everyField() {
		return SearchableFields.of(
				SearchableField.filterable("productId", ValueParser.uuid(ProductId::of), EQ, NE, IN, NIN).andSortable(),
				SearchableField.filterable("productName", (name, text) -> text, EQ, NE, CONTAINS, IN, NIN).andSortable()
						.ignoringCase(),
				SearchableField.filterable("quantity", ValueParser.integer(Quantity::of), EQ, NE, GT, GTE, LT, LTE,
						IN, NIN, BETWEEN).andSortable(),
				SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
						BETWEEN).andSortable(),
				SearchableField.filterable("updatedAt", ValueParser.instant(UpdatedAt::restore), GT, GTE, LT, LTE,
						BETWEEN).andSortable());
	}

}

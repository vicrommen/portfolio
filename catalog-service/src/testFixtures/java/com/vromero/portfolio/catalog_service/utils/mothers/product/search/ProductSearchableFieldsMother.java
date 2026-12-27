package com.vromero.portfolio.catalog_service.utils.mothers.product.search;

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

import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.CreatedAt;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * Creates white lists of the fields of a product for tests, so that adapters can be tested with
 * criteria accepted by a white list, as they receive them.
 */
public final class ProductSearchableFieldsMother {

	private ProductSearchableFieldsMother() {
	}

	/**
	 * Every part of a product that the read port can search, with every operator that suits it, sortable
	 * except the description, a long text that is only searched by a part of it.
	 */
	public static SearchableFields everyField() {
		return SearchableFields.of(
				SearchableField.filterable("id", ValueParser.uuid(ProductId::of), EQ, NE, IN, NIN).andSortable(),
				SearchableField.filterable("name", (name, text) -> text, EQ, NE, CONTAINS, IN, NIN).andSortable()
						.ignoringCase(),
				SearchableField.filterable("description", (name, text) -> text, CONTAINS).ignoringCase(),
				SearchableField.filterable("priceAmount", ValueParser.decimal(), EQ, NE, GT, GTE, LT, LTE, IN, NIN,
						BETWEEN).andSortable(),
				SearchableField.filterable("priceCurrency", ValueParser.currency(), EQ, NE, IN, NIN).andSortable(),
				SearchableField.filterable("status", ValueParser.enumeration(ProductStatus.class), EQ, NE, IN, NIN)
						.andSortable(),
				SearchableField.filterable("createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
						BETWEEN).andSortable(),
				SearchableField.filterable("updatedAt", ValueParser.instant(UpdatedAt::restore), GT, GTE, LT, LTE,
						BETWEEN).andSortable());
	}

}

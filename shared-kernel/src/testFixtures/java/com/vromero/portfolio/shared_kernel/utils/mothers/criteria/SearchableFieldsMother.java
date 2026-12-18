package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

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

import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Creates white lists and their fields for tests. Their names match the fields of
 * {@link FilterMother} and {@link SortMother}.
 */
public final class SearchableFieldsMother {

	private SearchableFieldsMother() {
	}

	/** A white list with the status, the creation instant and the name. */
	public static SearchableFields whiteList() {
		return SearchableFields.of(status(), createdAt(), name());
	}

	/** Filterable by equality, with its values kept as text, and not sortable. */
	public static SearchableField status() {
		return SearchableField.filterable("status", (name, text) -> text, EQ, NE, IN, NIN);
	}

	/**
	 * Filterable by range and sortable, its values read as instants and rejected as the domain does
	 * when malformed.
	 */
	public static SearchableField createdAt() {
		return SearchableField.filterable("createdAt", InstantMother::parse, GT, GTE, LT, LTE, BETWEEN).andSortable();
	}

	/** Text compared ignoring case. */
	public static SearchableField name() {
		return SearchableField.filterable("name", (name, text) -> text, EQ, CONTAINS).ignoringCase();
	}

}

package com.vromero.portfolio.shared_kernel.utils.mothers.hql;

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

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.Field;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.Fields;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Creates white list fields for tests. Their names match the fields of {@code FilterMother} and
 * {@code SortMother}.
 */
public final class FieldsMother {

	private FieldsMother() {
	}

	/** A white list with the status, the creation instant and the name. */
	public static Fields whiteList() {
		return Fields.of(status(), createdAt(), name());
	}

	/** Filterable by equality, not sortable. */
	public static Field status() {
		return Field.filterable("status", "o.status", (name, text) -> text, EQ, NE, IN, NIN);
	}

	/** Filterable by range and sortable, its values read as instants and rejected as the domain does when malformed. */
	public static Field createdAt() {
		return Field.filterable("createdAt", "o.createdAt", InstantMother::parse, GT, GTE, LT, LTE, BETWEEN).andSortable();
	}

	/** Text compared ignoring case. */
	public static Field name() {
		return Field.filterable("name", "o.name", (name, text) -> text, EQ, CONTAINS).ignoringCase();
	}

}

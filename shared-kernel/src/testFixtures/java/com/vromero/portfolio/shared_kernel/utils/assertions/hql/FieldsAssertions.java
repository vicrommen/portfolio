package com.vromero.portfolio.shared_kernel.utils.assertions.hql;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnknownFilterFieldException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedFilterOperatorException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedSortFieldException;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.Fields;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for the white list ({@link Fields}). The expected messages are defined here
 * once.
 */
public final class FieldsAssertions {

	private static final String FILTER_FIELD = "criteria.filter.field";
	private static final String FILTER_OPERATOR = "criteria.filter.operator";
	private static final String SORT_FIELD = "criteria.sort.field";

	private FieldsAssertions() {
	}

	public static void assertRejectedAsUnknownFilterField(String field, ThrowingCallable search) {
		ValueObjectAssertions.assertRejected(UnknownFilterFieldException.class, UnknownFilterFieldException.CODE, FILTER_FIELD,
				FILTER_FIELD + " must be a searchable field, but was " + field, search);
	}

	/** {@code supported} is written as the set prints it, for example {@code [EQ, IN]}. */
	public static void assertRejectedAsUnsupportedOperator(String field, String supported, FilterOperator operator,
			ThrowingCallable search) {
		ValueObjectAssertions.assertRejected(UnsupportedFilterOperatorException.class,
				UnsupportedFilterOperatorException.CODE, FILTER_OPERATOR,
				FILTER_OPERATOR + " of " + field + " must be one of " + supported + ", but was " + operator, search);
	}

	public static void assertRejectedAsUnsupportedSortField(String field, ThrowingCallable search) {
		ValueObjectAssertions.assertRejected(UnsupportedSortFieldException.class, UnsupportedSortFieldException.CODE, SORT_FIELD,
				SORT_FIELD + " must be a sortable field, but was " + field, search);
	}

}

package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableFields;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnknownFilterFieldException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedFilterOperatorException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedSortFieldException;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for the rejections of the white list of a search ({@link SearchableFields}).
 * The expected messages are defined here once.
 */
public final class SearchableFieldsAssertions {

	private static final String FILTER_FIELD = "criteria.filter.field";
	private static final String FILTER_OPERATOR = "criteria.filter.operator";
	private static final String SORT_FIELD = "criteria.sort.field";

	private SearchableFieldsAssertions() {
	}

	public static void assertRejectedAsUnknownFilterField(String field, ThrowingCallable validation) {
		ValueObjectAssertions.assertRejected(UnknownFilterFieldException.class, UnknownFilterFieldException.CODE,
				FILTER_FIELD, FILTER_FIELD + " must be a searchable field, but was " + field, validation);
	}

	/** {@code supported} is written as the set prints it, for example {@code [EQ, IN]}. */
	public static void assertRejectedAsUnsupportedOperator(String supported, FilterOperator operator,
			ThrowingCallable validation) {
		ValueObjectAssertions.assertRejected(UnsupportedFilterOperatorException.class,
				UnsupportedFilterOperatorException.CODE, FILTER_OPERATOR,
				FILTER_OPERATOR + " must be one of " + supported + ", but was " + operator, validation);
	}

	public static void assertRejectedAsUnsupportedSortField(String field, ThrowingCallable validation) {
		ValueObjectAssertions.assertRejected(UnsupportedSortFieldException.class, UnsupportedSortFieldException.CODE,
				SORT_FIELD, SORT_FIELD + " must be a sortable field, but was " + field, validation);
	}

}

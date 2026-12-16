package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Filter}. The expected messages are defined here once.
 */
public final class FilterAssertions {

	private static final String FIELD = "criteria.filter.field";
	private static final String OPERATOR = "criteria.filter.operator";
	private static final String VALUES = "criteria.filter.values";

	private FilterAssertions() {
	}

	public static void assertCreatedFrom(String field, FilterOperator operator, List<String> values, Filter actual) {
		assertThat(actual.field()).isEqualTo(field);
		assertThat(actual.operator()).isEqualTo(operator);
		assertThat(actual.values()).isEqualTo(values);
	}

	public static void assertEquals(Filter expected, Filter actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	/** A missing field is rejected as blank, like any text ({@code Text}). */
	public static void assertRejectedAsMissingField(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank(FIELD, creation);
	}

	public static void assertRejectedAsBlankField(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank(FIELD, creation);
	}

	public static void assertRejectedAsMissingOperator(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(OPERATOR, creation);
	}

	public static void assertRejectedAsMissingValues(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(VALUES, creation);
	}

	public static void assertRejectedAsNullValue(int index, ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsNullElement(VALUES, index, creation);
	}

	/** A wrong number of values is rejected in the filter, which tells its field and operator. */
	public static void assertRejectedAsWrongNumberOfValues(String field, FilterOperator operator, String expectedCount,
			int actualCount, ThrowingCallable creation) {
		FilterOperatorAssertions.assertRejectedAsWrongNumberOfValues(field, operator, VALUES, expectedCount, actualCount,
				creation);
	}

}

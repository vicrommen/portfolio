package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.WrongNumberOfFilterValuesException;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link FilterOperator}. The expected messages are defined here once.
 */
public final class FilterOperatorAssertions {

	private FilterOperatorAssertions() {
	}

	/**
	 * A wrong number of values is rejected in the filter of the given field and operator, named after
	 * the given name.
	 */
	public static void assertRejectedAsWrongNumberOfValues(String field, FilterOperator operator, String name,
			String expectedCount, int actualCount, ThrowingCallable creation) {
		InvalidFilterExceptionAssertions.assertRejectedInFilter(field, operator,
				cause -> ValueObjectAssertions.assertRejected(WrongNumberOfFilterValuesException.class,
						WrongNumberOfFilterValuesException.CODE, name,
						name + " must have " + expectedCount + " values, but had " + actualCount, cause),
				creation);
	}

}

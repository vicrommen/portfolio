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

	public static void assertRejectedAsWrongNumberOfValues(String name, String expectedCount, FilterOperator operator,
			int actualCount, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(WrongNumberOfFilterValuesException.class,
				WrongNumberOfFilterValuesException.CODE, name,
				name + " of " + operator + " must have " + expectedCount + " values, but had " + actualCount, creation);
	}

}

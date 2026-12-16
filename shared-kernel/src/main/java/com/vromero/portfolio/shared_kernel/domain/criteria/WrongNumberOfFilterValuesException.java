package com.vromero.portfolio.shared_kernel.domain.criteria;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a filter does not have the number of values its operator takes. The operator is not
 * named in the reason: the filter that wraps it ({@link InvalidFilterException}) tells it.
 */
public class WrongNumberOfFilterValuesException extends InvalidValueException {

	public static final String CODE = "criteria.filter.values-count";

	public WrongNumberOfFilterValuesException(String name, FilterOperator operator, int actualCount) {
		super(CODE, name, "must have " + expectedCount(operator) + " values, but had " + actualCount);
	}

	private static String expectedCount(FilterOperator operator) {
		if (operator.minValues() == operator.maxValues()) {
			return String.valueOf(operator.minValues());
		}
		return "between " + operator.minValues() + " and " + operator.maxValues();
	}

}

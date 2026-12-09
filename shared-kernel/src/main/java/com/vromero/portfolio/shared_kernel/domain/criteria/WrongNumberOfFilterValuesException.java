package com.vromero.portfolio.shared_kernel.domain.criteria;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a filter does not have the number of values its operator takes.
 */
public class WrongNumberOfFilterValuesException extends InvalidValueException {

	public static final String CODE = "criteria.filter.values-count";

	public WrongNumberOfFilterValuesException(String name, FilterOperator operator, int actualCount) {
		super(CODE, name, name + " of " + operator + " must have " + expectedCount(operator) + " values, but had "
				+ actualCount);
	}

	private static String expectedCount(FilterOperator operator) {
		if (operator.minValues() == operator.maxValues()) {
			return String.valueOf(operator.minValues());
		}
		return "between " + operator.minValues() + " and " + operator.maxValues();
	}

}

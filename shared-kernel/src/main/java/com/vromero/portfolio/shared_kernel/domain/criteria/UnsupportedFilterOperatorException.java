package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.Set;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a filter uses an operator that the white list does not allow for its field
 * (ADR-0039).
 */
public class UnsupportedFilterOperatorException extends InvalidValueException {

	public static final String CODE = "criteria.filter.operator-unsupported";

	public UnsupportedFilterOperatorException(String name, String field, Set<FilterOperator> supported,
			FilterOperator operator) {
		super(CODE, name, name + " of " + field + " must be one of " + supported + ", but was " + operator);
	}

}

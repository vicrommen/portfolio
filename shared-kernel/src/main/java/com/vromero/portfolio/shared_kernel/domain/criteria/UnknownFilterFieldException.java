package com.vromero.portfolio.shared_kernel.domain.criteria;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a filter names a field that is not in the white list of the searched aggregate
 * (ADR-0039).
 */
public class UnknownFilterFieldException extends InvalidValueException {

	public static final String CODE = "criteria.filter.field-unknown";

	public UnknownFilterFieldException(String name, String field) {
		super(CODE, name, name + " must be a searchable field, but was " + field);
	}

}

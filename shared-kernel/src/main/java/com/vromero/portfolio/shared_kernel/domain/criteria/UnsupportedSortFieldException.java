package com.vromero.portfolio.shared_kernel.domain.criteria;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a sort names a field that is not in the white list of the searched aggregate, or that
 * cannot be sorted by (ADR-0039).
 */
public class UnsupportedSortFieldException extends InvalidValueException {

	public static final String CODE = "criteria.sort.field-unsupported";

	public UnsupportedSortFieldException(String name, String field) {
		super(CODE, name, name + " must be a sortable field, but was " + field);
	}

}

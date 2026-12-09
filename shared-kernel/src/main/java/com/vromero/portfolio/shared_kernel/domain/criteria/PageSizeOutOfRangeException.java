package com.vromero.portfolio.shared_kernel.domain.criteria;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a page size is not between {@link PageSize#MIN} and {@link PageSize#MAX}.
 */
public class PageSizeOutOfRangeException extends InvalidValueException {

	public static final String CODE = "criteria.size.out-of-range";

	public PageSizeOutOfRangeException(String name, int size) {
		super(CODE, name, name + " must be between " + PageSize.MIN + " and " + PageSize.MAX + ", but was " + size);
	}

}

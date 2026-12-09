package com.vromero.portfolio.shared_kernel.domain.criteria;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a page number is negative. Pages start at 0.
 */
public class NegativePageException extends InvalidValueException {

	public static final String CODE = "criteria.page.negative";

	public NegativePageException(String name, int page) {
		super(CODE, name, name + " must not be negative: " + page);
	}

}

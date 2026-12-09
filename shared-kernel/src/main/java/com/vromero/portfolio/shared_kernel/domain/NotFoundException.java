package com.vromero.portfolio.shared_kernel.domain;

/**
 * Raised when an operation refers to an aggregate that does not exist (for example, a use case that
 * changes an order that is not stored).
 */
public class NotFoundException extends DomainException {

	public NotFoundException(String code, String message) {
		super(code, message);
	}

}

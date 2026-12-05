package com.vromero.portfolio.shared_kernel.domain;

/**
 * Raised when an operation breaks a business rule, although every value it receives is valid: for
 * example, an operation that the current state of an aggregate does not allow.
 */
public class BusinessRuleViolationException extends DomainException {

	public BusinessRuleViolationException(String code, String message) {
		super(code, message);
	}

}

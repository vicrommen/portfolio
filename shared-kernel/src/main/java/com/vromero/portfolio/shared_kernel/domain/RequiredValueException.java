package com.vromero.portfolio.shared_kernel.domain;

/**
 * Raised when a mandatory value is missing. Defines its error code and message once, so every
 * place that requires a value reports it the same way.
 */
public class RequiredValueException extends InvalidValueException {

	public static final String CODE = "value.required";

	/**
	 * @param field name of the missing field (for example, {@code "city"})
	 */
	public RequiredValueException(String field) {
		super(CODE, field, field + " must not be null");
	}

}

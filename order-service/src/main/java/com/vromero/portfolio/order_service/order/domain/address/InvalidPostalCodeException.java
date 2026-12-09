package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a postal code does not have a valid format, in general or for a specific country.
 */
public class InvalidPostalCodeException extends InvalidValueException {

	public static final String CODE = "value.invalid-postal-code";

	private InvalidPostalCodeException(PostalCode postalCode, String message) {
		super(CODE, postalCode.name(), message);
	}

	/** The postal code does not have the format of any country. */
	public static InvalidPostalCodeException malformed(PostalCode postalCode) {
		return new InvalidPostalCodeException(postalCode, postalCode.name() + " is not a valid postal code: " + postalCode.value());
	}

	/** The postal code does not have the format used in the country. */
	public static InvalidPostalCodeException notValidFor(PostalCode postalCode, String countryCode) {
		return new InvalidPostalCodeException(postalCode,
				postalCode.name() + " is not valid for " + countryCode + ": " + postalCode.value());
	}

}

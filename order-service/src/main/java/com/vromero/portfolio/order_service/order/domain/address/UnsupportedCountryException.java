package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a country is not one of the countries orders are shipped to.
 */
public class UnsupportedCountryException extends InvalidValueException {

	public static final String CODE = "value.unsupported-country";

	public UnsupportedCountryException(String name, String code) {
		super(CODE, name, name + " is not supported for shipping: " + code);
	}

}

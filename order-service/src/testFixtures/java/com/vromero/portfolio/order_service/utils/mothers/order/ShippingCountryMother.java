package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.ShippingCountry;

/**
 * Creates {@link ShippingCountry} values and country code inputs for tests.
 */
public final class ShippingCountryMother {

	private ShippingCountryMother() {
	}

	public static ShippingCountry random() {
		return ShippingCountry.SPAIN;
	}

	public static String lowerCaseCode() {
		return " es ";
	}

	/** An existing country that orders are not shipped to. */
	public static String unsupportedCode() {
		return "DE";
	}

}

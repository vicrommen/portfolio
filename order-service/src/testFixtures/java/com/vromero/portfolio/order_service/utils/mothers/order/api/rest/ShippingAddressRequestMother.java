package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Creates {@link ShippingAddressRequest} instances for tests: the request of an address, and copies
 * of one with one part changed, for the scenarios that reject it.
 */
public final class ShippingAddressRequestMother {

	private ShippingAddressRequestMother() {
	}

	public static ShippingAddressRequest random() {
		return from(AddressMother.random());
	}

	/** The request of the given address, as a client sends it. */
	public static ShippingAddressRequest from(Address address) {
		return new ShippingAddressRequest(address.line1().value(), valueOf(address.line2()), address.city().value(),
				valueOf(address.region()), address.postalCode().value(), address.country().code());
	}

	public static ShippingAddressRequest withLine1(ShippingAddressRequest address, String line1) {
		return new ShippingAddressRequest(line1, address.line2(), address.city(), address.region(),
				address.postalCode(), address.country());
	}

	public static ShippingAddressRequest withLine2(ShippingAddressRequest address, String line2) {
		return new ShippingAddressRequest(address.line1(), line2, address.city(), address.region(),
				address.postalCode(), address.country());
	}

	public static ShippingAddressRequest withCity(ShippingAddressRequest address, String city) {
		return new ShippingAddressRequest(address.line1(), address.line2(), city, address.region(),
				address.postalCode(), address.country());
	}

	public static ShippingAddressRequest withRegion(ShippingAddressRequest address, String region) {
		return new ShippingAddressRequest(address.line1(), address.line2(), address.city(), region,
				address.postalCode(), address.country());
	}

	public static ShippingAddressRequest withPostalCode(ShippingAddressRequest address, String postalCode) {
		return new ShippingAddressRequest(address.line1(), address.line2(), address.city(), address.region(),
				postalCode, address.country());
	}

	public static ShippingAddressRequest withCountry(ShippingAddressRequest address, String country) {
		return new ShippingAddressRequest(address.line1(), address.line2(), address.city(), address.region(),
				address.postalCode(), country);
	}

	private static String valueOf(Value<String> value) {
		return value == null ? null : value.value();
	}

}

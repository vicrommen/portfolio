package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Creates {@link ShippingAddressRequest} instances for tests. Each {@code withX} method returns a
 * valid Spanish address with a single part changed, which may be invalid or missing, for scenarios
 * about that part.
 */
public final class ShippingAddressRequestMother {

	private ShippingAddressRequestMother() {
	}

	/** The request of the given address, as a client sends it. */
	public static ShippingAddressRequest from(Address address) {
		return new ShippingAddressRequest(address.line1().value(), valueOf(address.line2()), address.city().value(),
				valueOf(address.region()), address.postalCode().value(), address.country().code());
	}

	public static ShippingAddressRequest withLine1(String line1) {
		ShippingAddressRequest a = valid();
		return new ShippingAddressRequest(line1, a.line2(), a.city(), a.region(), a.postalCode(), a.country());
	}

	public static ShippingAddressRequest withLine2(String line2) {
		ShippingAddressRequest a = valid();
		return new ShippingAddressRequest(a.line1(), line2, a.city(), a.region(), a.postalCode(), a.country());
	}

	public static ShippingAddressRequest withCity(String city) {
		ShippingAddressRequest a = valid();
		return new ShippingAddressRequest(a.line1(), a.line2(), city, a.region(), a.postalCode(), a.country());
	}

	public static ShippingAddressRequest withRegion(String region) {
		ShippingAddressRequest a = valid();
		return new ShippingAddressRequest(a.line1(), a.line2(), a.city(), region, a.postalCode(), a.country());
	}

	public static ShippingAddressRequest withPostalCode(String postalCode) {
		ShippingAddressRequest a = valid();
		return new ShippingAddressRequest(a.line1(), a.line2(), a.city(), a.region(), postalCode, a.country());
	}

	/** A valid Spanish address in another country, given by its code, which may be unsupported. */
	public static ShippingAddressRequest withCountry(String country) {
		ShippingAddressRequest a = valid();
		return new ShippingAddressRequest(a.line1(), a.line2(), a.city(), a.region(), a.postalCode(), country);
	}

	private static ShippingAddressRequest valid() {
		return from(AddressMother.inSpain());
	}

	private static String valueOf(Value<String> value) {
		return value == null ? null : value.value();
	}

}

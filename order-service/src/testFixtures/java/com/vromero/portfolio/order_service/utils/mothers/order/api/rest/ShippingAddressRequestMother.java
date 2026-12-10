package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.shared_kernel.domain.Value;

public final class ShippingAddressRequestMother {

	private ShippingAddressRequestMother() {
	}

	/** The request of the given address, as a client sends it. */
	public static ShippingAddressRequest from(Address address) {
		return new ShippingAddressRequest(address.line1().value(), valueOf(address.line2()), address.city().value(),
				valueOf(address.region()), address.postalCode().value(), address.country().code());
	}

	private static String valueOf(Value<String> value) {
		return value == null ? null : value.value();
	}

}

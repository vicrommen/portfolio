package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Builds the response of an address, so that every response that contains one answers it in the
 * same way.
 */
public final class AddressResponseAssembler {

	private AddressResponseAssembler() {
	}

	/**
	 * The response of an address. The optional parts it does not have ({@code line2} and
	 * {@code region}) are {@code null}, and the country is its ISO 3166-1 alpha-2 code.
	 */
	public static AddressResponse toResponse(Address address) {
		Objects.requireNonNull(address, "address must not be null");
		return new AddressResponse(address.line1().value(), ValueUtils.ofNullable(address.line2(), AddressLine2::value),
				address.city().value(), ValueUtils.ofNullable(address.region(), Region::value),
				address.postalCode().value(), address.country().code());
	}

}

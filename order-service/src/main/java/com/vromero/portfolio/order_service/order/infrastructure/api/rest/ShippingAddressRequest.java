package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

/**
 * A shipping address, as received in a request: a part of the request that places an order, and the
 * whole body of the request that changes the address of an order (ADR-0050). {@code line2} and
 * {@code region} are optional; {@code country} is an ISO 3166-1 alpha-2 code (for example,
 * {@code ES}).
 */
public record ShippingAddressRequest(String line1, String line2, String city, String region, String postalCode,
		String country) {

	/** An address with every part missing. */
	public static final ShippingAddressRequest EMPTY = new ShippingAddressRequest(null, null, null, null, null, null);

}

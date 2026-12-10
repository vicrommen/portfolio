package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

/**
 * A shipping address, as answered by the API, with the same shape as {@link ShippingAddressRequest}.
 * {@code line2} and {@code region} are {@code null} when the address has none; {@code country} is an
 * ISO 3166-1 alpha-2 code (for example, {@code ES}).
 */
public record AddressResponse(String line1, String line2, String city, String region, String postalCode,
		String country) {
}

package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import java.util.List;

/**
 * Body of the request that places an order. Nothing is validated here: missing parts are kept as
 * {@code null}, for the domain to reject (ADR-0043).
 */
public record PlaceOrderRequest(List<PlaceOrderLineRequest> lines, ShippingAddressRequest shippingAddress) {

	/** The shipping address, or one with every part missing if it was not sent, for the domain to reject. */
	ShippingAddressRequest shippingAddressOrEmpty() {
		return shippingAddress == null ? ShippingAddressRequest.EMPTY : shippingAddress;
	}

}

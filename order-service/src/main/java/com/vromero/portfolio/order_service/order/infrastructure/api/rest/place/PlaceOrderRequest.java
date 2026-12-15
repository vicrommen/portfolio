package com.vromero.portfolio.order_service.order.infrastructure.api.rest.place;

import java.util.List;

import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;

/**
 * Body of the request that places an order. Nothing is validated here: missing parts are kept as
 * {@code null}, for the domain to reject (ADR-0043).
 * <p>
 * Its paths that the domain names in another way are mapped (ADR-0070): the domain calls the unit
 * price of a line its {@code price}, names the parts of the shipping address by themselves
 * ({@code city}), and rejects lines in different currencies through their {@code total}.
 */
@DomainName(origin = "lines.price", target = "lines.unitPrice")
@DomainName(origin = "total", target = "lines")
@DomainName(origin = "line1", target = "shippingAddress.line1")
@DomainName(origin = "line2", target = "shippingAddress.line2")
@DomainName(origin = "city", target = "shippingAddress.city")
@DomainName(origin = "region", target = "shippingAddress.region")
@DomainName(origin = "postalCode", target = "shippingAddress.postalCode")
@DomainName(origin = "country", target = "shippingAddress.country")
public record PlaceOrderRequest(List<PlaceOrderLineRequest> lines, ShippingAddressRequest shippingAddress) {

	/** The shipping address, or one with every part missing if it was not sent, for the domain to reject. */
	ShippingAddressRequest shippingAddressOrEmpty() {
		return shippingAddress == null ? ShippingAddressRequest.EMPTY : shippingAddress;
	}

}

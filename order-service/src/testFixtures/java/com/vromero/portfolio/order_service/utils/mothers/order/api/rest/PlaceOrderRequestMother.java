package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import java.util.List;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.PlaceOrderRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;

public final class PlaceOrderRequestMother {

	private PlaceOrderRequestMother() {
	}

	public static PlaceOrderRequest random() {
		return new PlaceOrderRequest(List.of(PlaceOrderLineRequestMother.random()),
				ShippingAddressRequestMother.from(AddressMother.random()));
	}

	/** The request that places an order with the given lines and shipping address, as a client sends it. */
	public static PlaceOrderRequest from(OrderLines lines, Address shippingAddress) {
		return new PlaceOrderRequest(lines.value().stream().map(PlaceOrderLineRequestMother::from).toList(),
				ShippingAddressRequestMother.from(shippingAddress));
	}

	public static PlaceOrderRequest withoutShippingAddress() {
		return new PlaceOrderRequest(random().lines(), null);
	}

}

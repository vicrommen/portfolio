package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import java.util.List;

import com.vromero.portfolio.order_service.order.infrastructure.api.rest.PlaceOrderRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;

public final class PlaceOrderRequestMother {

	private PlaceOrderRequestMother() {
	}

	public static PlaceOrderRequest random() {
		return new PlaceOrderRequest(List.of(PlaceOrderLineRequestMother.random()),
				ShippingAddressRequestMother.from(AddressMother.random()));
	}

	public static PlaceOrderRequest withoutShippingAddress() {
		return new PlaceOrderRequest(random().lines(), null);
	}

}

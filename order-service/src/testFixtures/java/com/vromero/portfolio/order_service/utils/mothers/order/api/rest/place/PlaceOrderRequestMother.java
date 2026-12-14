package com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place;

import java.util.ArrayList;
import java.util.function.UnaryOperator;
import java.util.List;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.place.PlaceOrderLineRequest;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.place.PlaceOrderRequest;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother;

/**
 * Creates {@link PlaceOrderRequest} instances for tests: valid requests, and copies of a request with
 * one value changed, for the scenarios that reject it.
 */
public final class PlaceOrderRequestMother {

	private PlaceOrderRequestMother() {
	}

	public static PlaceOrderRequest random() {
		return new PlaceOrderRequest(List.of(PlaceOrderLineRequestMother.random()),
				ShippingAddressRequestMother.from(AddressMother.random()));
	}

	/** The request that places an order with the given lines and shipping address. */
	public static PlaceOrderRequest from(OrderLines lines, Address shippingAddress) {
		return new PlaceOrderRequest(lines.value().stream().map(PlaceOrderLineRequestMother::from).toList(),
				ShippingAddressRequestMother.from(shippingAddress));
	}

	public static PlaceOrderRequest withoutShippingAddress() {
		return withoutShippingAddress(random());
	}

	public static PlaceOrderRequest withoutShippingAddress(PlaceOrderRequest request) {
		return new PlaceOrderRequest(request.lines(), null);
	}

	/** The request with the given lines, which may be {@code null} or contain {@code null}. */
	public static PlaceOrderRequest withLines(PlaceOrderRequest request, List<PlaceOrderLineRequest> lines) {
		return new PlaceOrderRequest(lines, request.shippingAddress());
	}

	/** The request with the line at the given index changed, or replaced by {@code null}. */
	public static PlaceOrderRequest withLine(PlaceOrderRequest request, int index,
			UnaryOperator<PlaceOrderLineRequest> change) {
		List<PlaceOrderLineRequest> lines = new ArrayList<>(request.lines());
		lines.set(index, change.apply(lines.get(index)));
		return withLines(request, lines);
	}

	/** The request with its shipping address changed. */
	public static PlaceOrderRequest withShippingAddress(PlaceOrderRequest request,
			UnaryOperator<ShippingAddressRequest> change) {
		return new PlaceOrderRequest(request.lines(), change.apply(request.shippingAddress()));
	}

}

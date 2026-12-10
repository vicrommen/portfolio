package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import java.util.Arrays;
import java.util.List;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.PlaceOrderLineRequest;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.PlaceOrderRequest;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;

/**
 * Creates {@link PlaceOrderRequest} instances for tests. Each {@code withX} method returns a valid
 * request with a single part changed, which may be invalid or missing, for scenarios about that part.
 */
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

	/** A request with the given lines, which may be none or contain missing lines. */
	public static PlaceOrderRequest withLines(PlaceOrderLineRequest... lines) {
		return new PlaceOrderRequest(Arrays.asList(lines), random().shippingAddress());
	}

	public static PlaceOrderRequest withoutLines() {
		return new PlaceOrderRequest(null, random().shippingAddress());
	}

	/** A request with a single line, which may be invalid. */
	public static PlaceOrderRequest withLine(PlaceOrderLineRequest line) {
		return withLines(line);
	}

	/** A request shipped to the given address, which may be invalid. */
	public static PlaceOrderRequest withShippingAddress(ShippingAddressRequest shippingAddress) {
		return new PlaceOrderRequest(random().lines(), shippingAddress);
	}

	public static PlaceOrderRequest withoutShippingAddress() {
		return withShippingAddress(null);
	}

}

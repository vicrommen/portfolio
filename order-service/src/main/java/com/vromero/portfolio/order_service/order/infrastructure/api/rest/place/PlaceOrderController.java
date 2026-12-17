package com.vromero.portfolio.order_service.order.infrastructure.api.rest.place;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.vromero.portfolio.order_service.order.application.place.PlaceOrder;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponseAssembler;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;

/**
 * Endpoint of the use case that places an order: {@code POST /api/v1/orders}.
 * <p>
 * Answers {@code 201 Created} with the new order, its location and its ETag (ADR-0048). The order is
 * placed for the authenticated user, the subject ({@code sub}) of the access token. The request is not
 * validated here: the domain rejects missing or invalid parts (ADR-0050).
 */
@RestController
public class PlaceOrderController extends ApiV1Controller {

	private final PlaceOrder placeOrder;

	public PlaceOrderController(PlaceOrder placeOrder) {
		this.placeOrder = placeOrder;
	}

	@PostMapping("/orders")
	public ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request,
			@AuthenticationPrincipal Jwt accessToken) {
		ShippingAddressRequest address = request.shippingAddressOrEmpty();
		// The customer is the authenticated user: the subject of the access token.
		UUID customerId = UUID.fromString(accessToken.getSubject());

		Order order = placeOrder.place(customerId, PlaceOrderLineRequest.toLines(request.lines()), address.line1(),
				address.line2(), address.city(), address.region(), address.postalCode(), address.country());

		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(order.id().value())
				.toUri();
		return ETaggedResponses.created(location, order.version(), OrderResponseAssembler.toResponse(order));
	}

}

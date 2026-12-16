package com.vromero.portfolio.order_service.order.infrastructure.api.rest.changeshippingaddress;

import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.order_service.order.application.changeshippingaddress.ChangeShippingAddress;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponseAssembler;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETags;

/**
 * Endpoint of the use case that changes the shipping address of an order:
 * {@code PATCH /api/v1/orders/{id}/shipping-address}, with the ETag of the order the client read in
 * {@code If-Match}.
 * <p>
 * Answers {@code 200 OK} with the order and its new ETag (ADR-0048). Sending the address the order
 * already has changes nothing and answers the order as it is.
 */
@RestController
public class ChangeShippingAddressController extends ApiV1Controller {

	private final ChangeShippingAddress changeShippingAddress;

	public ChangeShippingAddressController(ChangeShippingAddress changeShippingAddress) {
		this.changeShippingAddress = changeShippingAddress;
	}

	@PatchMapping("/orders/{id}/shipping-address")
	public ResponseEntity<OrderResponse> change(@PathVariable @DomainName(origin = "orderId", target = "id") UUID id,
			@RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
			@RequestBody ShippingAddressRequest request) {
		Order order = changeShippingAddress.change(id, ETags.versionFromIfMatch(ifMatch), request.line1(),
				request.line2(), request.city(), request.region(), request.postalCode(), request.country());
		return ETaggedResponses.ok(order.version(), OrderResponseAssembler.toResponse(order));
	}

}

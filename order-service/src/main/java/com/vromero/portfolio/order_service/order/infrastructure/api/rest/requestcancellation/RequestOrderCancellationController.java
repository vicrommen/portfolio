package com.vromero.portfolio.order_service.order.infrastructure.api.rest.requestcancellation;

import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.order_service.order.application.requestcancellation.RequestOrderCancellation;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETags;

/**
 * Endpoint of the use case that requests the cancellation of an order:
 * {@code POST /api/v1/orders/{id}/cancel}, with the ETag of the order the client read in
 * {@code If-Match}.
 * <p>
 * Answers {@code 200 OK} with the order and its new ETag (ADR-0048). Requesting it again with the same
 * reason changes nothing and answers the order as it is. An order that is not confirmed is answered with
 * {@code 409 Conflict}: while it is pending, the client has to wait.
 */
@RestController
public class RequestOrderCancellationController extends ApiV1Controller {

	private final RequestOrderCancellation requestOrderCancellation;

	public RequestOrderCancellationController(RequestOrderCancellation requestOrderCancellation) {
		this.requestOrderCancellation = requestOrderCancellation;
	}

	@PostMapping("/orders/{id}/cancel")
	public ResponseEntity<OrderResponse> request(@PathVariable @DomainName(origin = "orderId", target = "id") UUID id,
			@RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
			@RequestBody RequestOrderCancellationRequest request) {
		Order order = requestOrderCancellation.request(id, ETags.versionFromIfMatch(ifMatch),
				request.cancellationReason());
		return ETaggedResponses.ok(order.version(), OrderResponseAssembler.toResponse(order));
	}

}

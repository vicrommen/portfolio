package com.vromero.portfolio.order_service.order.infrastructure.api.rest.get;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.order_service.order.application.get.GetOrder;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;

/**
 * Endpoint of the use case that gets an order: {@code GET /api/v1/orders/{id}}.
 * <p>
 * Answers {@code 200 OK} with the order and its ETag, or {@code 304 Not Modified} when
 * {@code If-None-Match} has the current ETag (ADR-0048).
 */
@RestController
public class GetOrderController extends ApiV1Controller {

	private final GetOrder getOrder;

	public GetOrderController(GetOrder getOrder) {
		this.getOrder = getOrder;
	}

	@GetMapping("/orders/{id}")
	public ResponseEntity<OrderResponse> get(@PathVariable @DomainName(origin = "orderId", target = "id") UUID id) {
		Order order = getOrder.get(id);
		return ETaggedResponses.ok(order.version(), OrderResponseAssembler.toResponse(order));
	}

}

package com.vromero.portfolio.order_service.order.infrastructure.api.rest.search;

import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.order_service.order.application.search.SearchOrders;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponseAssembler;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.CriteriaQueryString;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;

/**
 * Endpoint of the use case that searches orders: {@code GET /api/v1/orders}.
 * <p>
 * The criteria are read from the query string ({@link CriteriaQueryString}): filters such as
 * {@code status[in]=CONFIRMED&status[in]=CANCELLED}, sorts such as {@code sort=createdAt,desc}, and the
 * page and its size, {@code 0} and {@code 20} by default. Answers {@code 200 OK} with the page of
 * orders, without an ETag, since the results of a search have no version (ADR-0048).
 */
@RestController
public class SearchOrdersController extends ApiV1Controller {

	private final SearchOrders searchOrders;

	public SearchOrdersController(SearchOrders searchOrders) {
		this.searchOrders = searchOrders;
	}

	@GetMapping("/orders")
	public PageResponse<OrderResponse> search(
			@RequestParam @DomainName(origin = "criteria.sort.field", target = "sort")
			MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = "0") @DomainName(origin = "criteria.page", target = "page") int page,
			@RequestParam(defaultValue = "20") @DomainName(origin = "criteria.size", target = "size") int size) {
		Page<Order> orders = searchOrders.search(CriteriaQueryString.parse(parameters, page, size));
		return PageResponse.of(orders, OrderResponseAssembler::toResponse);
	}

}

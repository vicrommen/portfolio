package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredAsPlaced;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.vromero.portfolio.order_service.AbstractIntegrationTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.PlaceOrderRequestMother;

/**
 * Places orders through the REST API, from the HTTP request to the database.
 */
@AutoConfigureRestTestClient
class PlaceOrderIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private RestTestClient client;

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void storesTheOrderAndAnswersItWithItsLocationAndETag() {
		// Given the request of an order with two lines, shipped to an address with every part
		OrderLines lines = OrderLinesMother.random();
		Address shippingAddress = AddressMother.inSpain();
		PlaceOrderRequest request = PlaceOrderRequestMother.from(lines, shippingAddress);

		// When it is placed
		EntityExchangeResult<OrderResponse> result = client.post()
				.uri("/api/v1/orders")
				.body(request)
				.exchange()
				.expectStatus().isCreated()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody(OrderResponse.class)
				.returnResult();

		// Then it is stored as a new pending order, with the lines and the address of the request
		OrderResponse response = result.getResponseBody();
		Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
		assertStoredAsPlaced(lines, shippingAddress, stored);

		// And the response represents the stored order, and points to it
		assertRepresents(stored, response);
		URI location = result.getResponseHeaders().getLocation();
		assertThat(location).isNotNull();
		assertThat(location.getPath()).isEqualTo("/api/v1/orders/" + response.id());
	}

}

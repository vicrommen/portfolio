package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;

class OrderResponseAssemblerTest {

	@ParameterizedTest
	@EnumSource(OrderStatus.class)
	void representsEveryPartOfTheOrderInEveryStatus(OrderStatus status) {
		// Given an order in the status, with the reasons it requires and without the others
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When its response is built
		OrderResponse response = OrderResponseAssembler.toResponse(order);

		// Then it represents the order, its lines and its shipping address
		assertRepresents(order, response);
	}

}

package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderLineResponseAssertions.assertRepresents;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;

class OrderLineResponseAssemblerTest {

	@Test
	void representsEveryPartOfTheLineAndItsTotal() {
		// Given a line
		OrderLine line = OrderLineMother.random();

		// When its response is built
		OrderLineResponse response = OrderLineResponseAssembler.toResponse(line);

		// Then it represents the line, with its total
		assertRepresents(line, response);
	}

}

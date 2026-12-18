package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPlaced;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.order.domain.event.OrderPlaced;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class OrderPlacedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final OrderPlacedOutboxEventMapper mapper = new OrderPlacedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesThePlacedOrderWithItsCustomerAndTotal() {
		// Given a placed order
		Result<Order, OrderEvent> placed = Order.place(CustomerIdMother.random(), OrderLinesMother.random(),
				AddressMother.random(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((OrderPlaced) placed.event().orElseThrow());

		// Then it is an order.placed.v1 event of the order, with its customer and its total as text
		assertPlaced(placed.value(), event);
	}

}

package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertConfirmed;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.event.OrderConfirmed;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class OrderConfirmedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final OrderConfirmedOutboxEventMapper mapper =
			new OrderConfirmedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheConfirmedOrder() {
		// Given a pending order that is confirmed
		Order order = OrderMother.random();
		Result<Order, OrderEvent> result = order.confirm(clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((OrderConfirmed) result.event().orElseThrow());

		// Then it is an order.confirmed.v1 event of the order
		assertConfirmed(result.value(), event);
	}

}

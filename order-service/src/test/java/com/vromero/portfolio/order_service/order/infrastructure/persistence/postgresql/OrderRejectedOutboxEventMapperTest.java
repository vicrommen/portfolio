package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertRejected;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.event.OrderRejected;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.utils.mothers.order.RejectionReasonMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class OrderRejectedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final OrderRejectedOutboxEventMapper mapper = new OrderRejectedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheRejectedOrderWithItsReason() {
		// Given a pending order that is rejected with a reason
		Order order = OrderMother.random();
		Result<Order, OrderEvent> result = order.reject(RejectionReasonMother.random(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((OrderRejected) result.event().orElseThrow());

		// Then it is an order.rejected.v1 event of the order, with the reason
		assertRejected(result.value(), event);
	}

}

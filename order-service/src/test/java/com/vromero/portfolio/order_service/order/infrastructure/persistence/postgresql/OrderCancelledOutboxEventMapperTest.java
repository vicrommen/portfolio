package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertCancelled;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.event.OrderCancelled;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class OrderCancelledOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final OrderCancelledOutboxEventMapper mapper =
			new OrderCancelledOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheCancelledOrderWithTheReasonOfItsCancellation() {
		// Given an order whose cancellation was requested, which is cancelled
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLATION_REQUESTED);
		Result<Order, OrderEvent> result = order.cancel(clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((OrderCancelled) result.event().orElseThrow());

		// Then it is an order.cancelled.v1 event of the order, with the reason given when its cancellation was requested
		assertCancelled(result.value(), event);
	}

}

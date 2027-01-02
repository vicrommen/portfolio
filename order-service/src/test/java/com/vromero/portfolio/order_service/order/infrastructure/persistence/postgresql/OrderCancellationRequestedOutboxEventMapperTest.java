package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertCancellationRequested;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.event.OrderCancellationRequested;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.utils.mothers.order.CancellationReasonMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class OrderCancellationRequestedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final OrderCancellationRequestedOutboxEventMapper mapper =
			new OrderCancellationRequestedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheRequestedCancellationWithItsReason() {
		// Given the cancellation of a confirmed order requested with a reason
		Order order = OrderMother.confirmed();
		Result<Order, OrderEvent> requested = order.requestCancellation(order.version(),
				CancellationReasonMother.random(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent(
				(OrderCancellationRequested) requested.event().orElseThrow());

		// Then it is an order.cancellation-requested.v1 event of the order, with the reason
		assertCancellationRequested(requested.value(), event);
	}

}

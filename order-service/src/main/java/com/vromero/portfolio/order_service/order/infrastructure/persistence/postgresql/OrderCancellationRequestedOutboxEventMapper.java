package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.event.OrderCancellationRequested;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link OrderCancellationRequested} into a row of the outbox, of type
 * {@code order.cancellation-requested.v1}: the order and the reason given by the customer.
 */
@Component
class OrderCancellationRequestedOutboxEventMapper extends OrderEventMapper<OrderCancellationRequested> {

	OrderCancellationRequestedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<OrderCancellationRequested> eventType() {
		return OrderCancellationRequested.class;
	}

	@Override
	protected String type() {
		return "order.cancellation-requested.v1";
	}

	@Override
	protected Object payload(OrderCancellationRequested requested) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orderId", requested.orderId().value());
		payload.put("cancellationReason", requested.cancellationReason().value());
		payload.put("occurredAt", requested.occurredAt());
		return payload;
	}

}

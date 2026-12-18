package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.event.OrderCancelled;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link OrderCancelled} into a row of the outbox, of type {@code order.cancelled.v1}: the order and the reason given when its cancellation was requested.
 */
@Component
class OrderCancelledOutboxEventMapper extends OrderEventMapper<OrderCancelled> {

	OrderCancelledOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<OrderCancelled> eventType() {
		return OrderCancelled.class;
	}

	@Override
	protected String type() {
		return "order.cancelled.v1";
	}

	@Override
	protected Object payload(OrderCancelled event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orderId", event.orderId().value());
		payload.put("cancellationReason", event.cancellationReason().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.event.OrderConfirmed;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link OrderConfirmed} into a row of the outbox, of type {@code order.confirmed.v1}: the order that was confirmed.
 */
@Component
class OrderConfirmedOutboxEventMapper extends OrderEventMapper<OrderConfirmed> {

	OrderConfirmedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<OrderConfirmed> eventType() {
		return OrderConfirmed.class;
	}

	@Override
	protected String type() {
		return "order.confirmed.v1";
	}

	@Override
	protected Object payload(OrderConfirmed event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orderId", event.orderId().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

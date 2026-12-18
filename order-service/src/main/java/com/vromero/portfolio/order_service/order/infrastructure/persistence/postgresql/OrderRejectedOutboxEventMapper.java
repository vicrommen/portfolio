package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.event.OrderRejected;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link OrderRejected} into a row of the outbox, of type {@code order.rejected.v1}: the order and the reason it was rejected.
 */
@Component
class OrderRejectedOutboxEventMapper extends OrderEventMapper<OrderRejected> {

	OrderRejectedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<OrderRejected> eventType() {
		return OrderRejected.class;
	}

	@Override
	protected String type() {
		return "order.rejected.v1";
	}

	@Override
	protected Object payload(OrderRejected event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orderId", event.orderId().value());
		payload.put("rejectionReason", event.rejectionReason().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

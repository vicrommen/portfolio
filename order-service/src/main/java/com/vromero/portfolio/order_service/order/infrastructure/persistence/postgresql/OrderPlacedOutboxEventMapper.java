package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.event.OrderPlaced;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link OrderPlaced} into a row of the outbox, of type {@code order.placed.v1}: the order,
 * its customer and its total. Which other data its consumers need is still to be decided.
 */
@Component
class OrderPlacedOutboxEventMapper extends OrderEventMapper<OrderPlaced> {

	OrderPlacedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<OrderPlaced> eventType() {
		return OrderPlaced.class;
	}

	@Override
	protected String type() {
		return "order.placed.v1";
	}

	@Override
	protected Object payload(OrderPlaced placed) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orderId", placed.orderId().value());
		payload.put("customerId", placed.customerId().value());
		// As text in plain notation, so the message does not depend on how the JSON mapper writes decimals
		payload.put("totalAmount", placed.total().amount().toPlainString());
		payload.put("totalCurrency", placed.total().currency().getCurrencyCode());
		payload.put("occurredAt", placed.occurredAt());
		return payload;
	}

}

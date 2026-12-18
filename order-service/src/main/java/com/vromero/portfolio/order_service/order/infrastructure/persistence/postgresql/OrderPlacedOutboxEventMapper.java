package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.event.OrderPlaced;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link OrderPlaced} into a row of the outbox, of type {@code order.placed.v1}: every part of
 * the order that was placed (its customer, its lines, its total and its shipping address), so its
 * consumers do not have to query the order (ADR-0030).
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
		payload.put("lines", placed.lines().value().stream().map(OrderPlacedOutboxEventMapper::line).toList());
		payload.put("total", money(placed.total()));
		payload.put("shippingAddress", address(placed.shippingAddress()));
		payload.put("occurredAt", placed.occurredAt());
		return payload;
	}

	/** A line of the order: the product, its unit price, the quantity and the total of the line. */
	private static Map<String, Object> line(OrderLine line) {
		Map<String, Object> json = new LinkedHashMap<>();
		json.put("productId", line.productId().value());
		json.put("productName", line.productName().value());
		json.put("unitPrice", money(line.unitPrice()));
		json.put("quantity", line.quantity().value());
		json.put("total", money(line.total()));
		return json;
	}

}

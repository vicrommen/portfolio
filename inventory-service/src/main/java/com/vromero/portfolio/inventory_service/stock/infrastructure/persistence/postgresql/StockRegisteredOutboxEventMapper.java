package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockRegistered;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link StockRegistered} into a row of the outbox, of type {@code stock.registered.v1}: the
 * product, its name and the units its stock starts with.
 */
@Component
class StockRegisteredOutboxEventMapper extends StockEventMapper<StockRegistered> {

	StockRegisteredOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<StockRegistered> eventType() {
		return StockRegistered.class;
	}

	@Override
	protected String type() {
		return "stock.registered.v1";
	}

	@Override
	protected Object payload(StockRegistered event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", event.productId().value());
		payload.put("productName", event.productName().value());
		payload.put("quantity", event.quantity().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

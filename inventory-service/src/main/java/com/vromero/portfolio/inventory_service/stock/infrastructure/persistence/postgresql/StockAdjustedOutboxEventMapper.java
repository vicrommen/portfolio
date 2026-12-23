package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockAdjusted;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link StockAdjusted} into a row of the outbox, of type {@code stock.adjusted.v1}: the
 * product, the movement with its change, negative when units leave, and the units after it.
 */
@Component
class StockAdjustedOutboxEventMapper extends StockEventMapper<StockAdjusted> {

	StockAdjustedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<StockAdjusted> eventType() {
		return StockAdjusted.class;
	}

	@Override
	protected String type() {
		return "stock.adjusted.v1";
	}

	@Override
	protected Object payload(StockAdjusted event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", event.productId().value());
		payload.put("movementId", event.movementId().value());
		payload.put("change", event.change().value());
		payload.put("quantity", event.quantity().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

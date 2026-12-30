package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockReserved;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link StockReserved} into a row of the outbox, of type {@code stock.reserved.v1}: the
 * product, the movement with its change, negative because its units would leave, and the
 * units reserved after it.
 */
@Component
class StockReservedOutboxEventMapper extends StockEventMapper<StockReserved> {

	StockReservedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<StockReserved> eventType() {
		return StockReserved.class;
	}

	@Override
	protected String type() {
		return "stock.reserved.v1";
	}

	@Override
	protected Object payload(StockReserved event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", event.productId().value());
		payload.put("movementId", event.movementId().value());
		payload.put("change", event.change().value());
		payload.put("reserved", event.reserved().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

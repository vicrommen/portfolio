package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationCancelled;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link StockReservationCancelled} into a row of the outbox, of type
 * {@code stock.reservation-cancelled.v1}: the product, the movement with its change, negative because its units
 * would have left, and the units reserved after it.
 */
@Component
class StockReservationCancelledOutboxEventMapper extends StockEventMapper<StockReservationCancelled> {

	StockReservationCancelledOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<StockReservationCancelled> eventType() {
		return StockReservationCancelled.class;
	}

	@Override
	protected String type() {
		return "stock.reservation-cancelled.v1";
	}

	@Override
	protected Object payload(StockReservationCancelled event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", event.productId().value());
		payload.put("movementId", event.movementId().value());
		payload.put("change", event.change().value());
		payload.put("reserved", event.reserved().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

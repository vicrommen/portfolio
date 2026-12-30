package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationConfirmed;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link StockReservationConfirmed} into a row of the outbox, of type
 * {@code stock.reservation-confirmed.v1}: the product, the movement with its change, negative because its units
 * leave, and the units in stock and reserved after it.
 */
@Component
class StockReservationConfirmedOutboxEventMapper extends StockEventMapper<StockReservationConfirmed> {

	StockReservationConfirmedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<StockReservationConfirmed> eventType() {
		return StockReservationConfirmed.class;
	}

	@Override
	protected String type() {
		return "stock.reservation-confirmed.v1";
	}

	@Override
	protected Object payload(StockReservationConfirmed event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", event.productId().value());
		payload.put("movementId", event.movementId().value());
		payload.put("change", event.change().value());
		payload.put("quantity", event.quantity().value());
		payload.put("reserved", event.reserved().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

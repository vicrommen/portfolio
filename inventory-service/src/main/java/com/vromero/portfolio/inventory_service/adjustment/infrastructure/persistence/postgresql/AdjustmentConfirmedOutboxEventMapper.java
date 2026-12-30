package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentConfirmed;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link AdjustmentConfirmed} into a row of the outbox, of type {@code adjustment.confirmed.v1}: the
 * adjustment and the change of each product, negative because its units left.
 */
@Component
class AdjustmentConfirmedOutboxEventMapper extends AdjustmentEventMapper<AdjustmentConfirmed> {

	AdjustmentConfirmedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<AdjustmentConfirmed> eventType() {
		return AdjustmentConfirmed.class;
	}

	@Override
	protected String type() {
		return "adjustment.confirmed.v1";
	}

	@Override
	protected Object payload(AdjustmentConfirmed event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("adjustmentId", event.adjustmentId().value());
		payload.put("changes", changesOf(event));
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

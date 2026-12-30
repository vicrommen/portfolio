package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentCancelled;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link AdjustmentCancelled} into a row of the outbox, of type {@code adjustment.cancelled.v1}: the
 * adjustment and the change of each product, negative because its units would have left.
 */
@Component
class AdjustmentCancelledOutboxEventMapper extends AdjustmentEventMapper<AdjustmentCancelled> {

	AdjustmentCancelledOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<AdjustmentCancelled> eventType() {
		return AdjustmentCancelled.class;
	}

	@Override
	protected String type() {
		return "adjustment.cancelled.v1";
	}

	@Override
	protected Object payload(AdjustmentCancelled event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("adjustmentId", event.adjustmentId().value());
		payload.put("changes", changesOf(event));
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

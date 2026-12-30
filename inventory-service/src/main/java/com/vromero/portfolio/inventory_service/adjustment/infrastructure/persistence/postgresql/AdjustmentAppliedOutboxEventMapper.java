package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentApplied;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link AdjustmentApplied} into a row of the outbox, of type {@code adjustment.applied.v1}: the
 * adjustment and the change of each product, positive when its units entered and negative when they left.
 */
@Component
class AdjustmentAppliedOutboxEventMapper extends AdjustmentEventMapper<AdjustmentApplied> {

	AdjustmentAppliedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<AdjustmentApplied> eventType() {
		return AdjustmentApplied.class;
	}

	@Override
	protected String type() {
		return "adjustment.applied.v1";
	}

	@Override
	protected Object payload(AdjustmentApplied event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("adjustmentId", event.adjustmentId().value());
		payload.put("changes", changesOf(event));
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

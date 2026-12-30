package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentReserved;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link AdjustmentReserved} into a row of the outbox, of type {@code adjustment.reserved.v1}: the
 * adjustment and the change of each product, negative because its units would leave.
 */
@Component
class AdjustmentReservedOutboxEventMapper extends AdjustmentEventMapper<AdjustmentReserved> {

	AdjustmentReservedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<AdjustmentReserved> eventType() {
		return AdjustmentReserved.class;
	}

	@Override
	protected String type() {
		return "adjustment.reserved.v1";
	}

	@Override
	protected Object payload(AdjustmentReserved event) {
		List<Map<String, Object>> changes = new ArrayList<>();
		event.changes().forEach((productId, change) -> changes
				.add(Map.of("productId", productId.value(), "change", change.value())));

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("adjustmentId", event.adjustmentId().value());
		payload.put("changes", changes);
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

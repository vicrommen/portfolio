package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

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

}

package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockRenamed;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link StockRenamed} into a row of the outbox, of type {@code stock.renamed.v1}: the product and
 * its new name.
 */
@Component
class StockRenamedOutboxEventMapper extends StockEventMapper<StockRenamed> {

	StockRenamedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<StockRenamed> eventType() {
		return StockRenamed.class;
	}

	@Override
	protected String type() {
		return "stock.renamed.v1";
	}

	@Override
	protected Object payload(StockRenamed event) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", event.productId().value());
		payload.put("productName", event.productName().value());
		payload.put("occurredAt", event.occurredAt());
		return payload;
	}

}

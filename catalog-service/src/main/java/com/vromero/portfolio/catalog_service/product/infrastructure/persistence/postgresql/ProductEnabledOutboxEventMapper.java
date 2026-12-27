package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.catalog_service.product.domain.event.ProductEnabled;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link ProductEnabled} into a row of the outbox, of type {@code product.enabled.v1}: only its id, since
 * the event itself tells its new status.
 */
@Component
class ProductEnabledOutboxEventMapper extends ProductEventMapper<ProductEnabled> {

	ProductEnabledOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<ProductEnabled> eventType() {
		return ProductEnabled.class;
	}

	@Override
	protected String type() {
		return "product.enabled.v1";
	}

	@Override
	protected Object payload(ProductEnabled enabled) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", enabled.productId().value());
		payload.put("occurredAt", enabled.occurredAt());
		return payload;
	}

}

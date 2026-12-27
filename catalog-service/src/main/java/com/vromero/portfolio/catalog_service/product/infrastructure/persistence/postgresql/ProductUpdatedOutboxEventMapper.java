package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.catalog_service.product.domain.event.ProductUpdated;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link ProductUpdated} into a row of the outbox, of type {@code product.updated.v1}: its name, its
 * description and its price after the change, whichever of them changed.
 */
@Component
class ProductUpdatedOutboxEventMapper extends ProductEventMapper<ProductUpdated> {

	ProductUpdatedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<ProductUpdated> eventType() {
		return ProductUpdated.class;
	}

	@Override
	protected String type() {
		return "product.updated.v1";
	}

	@Override
	protected Object payload(ProductUpdated updated) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", updated.productId().value());
		payload.put("name", updated.name().value());
		payload.put("description", updated.description().value());
		payload.put("price", money(updated.price()));
		payload.put("occurredAt", updated.occurredAt());
		return payload;
	}

}

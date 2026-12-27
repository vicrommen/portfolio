package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.catalog_service.product.domain.event.ProductCreated;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link ProductCreated} into a row of the outbox, of type {@code product.created.v1}: every part of
 * the product that was created (its name, its description and its price), so its consumers do not have to
 * query it (ADR-0030).
 */
@Component
class ProductCreatedOutboxEventMapper extends ProductEventMapper<ProductCreated> {

	ProductCreatedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<ProductCreated> eventType() {
		return ProductCreated.class;
	}

	@Override
	protected String type() {
		return "product.created.v1";
	}

	@Override
	protected Object payload(ProductCreated created) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", created.productId().value());
		payload.put("name", created.name().value());
		payload.put("description", created.description().value());
		payload.put("price", money(created.price()));
		payload.put("occurredAt", created.occurredAt());
		return payload;
	}

}

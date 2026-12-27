package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductUpdated;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link ProductUpdated} into a row of the outbox, of type {@code product.updated.v1}: the new
 * name, description and price of the product, each one {@code null} if it did not change (ADR-0083).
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
		payload.put("name", updated.name().map(ProductName::value).orElse(null));
		payload.put("description", updated.description().map(Description::value).orElse(null));
		payload.put("price", updated.price().map(ProductEventMapper::money).orElse(null));
		payload.put("occurredAt", updated.occurredAt());
		return payload;
	}

}

package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.catalog_service.product.domain.event.ProductDiscontinued;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link ProductDiscontinued} into a row of the outbox, of type {@code product.discontinued.v1}: only its id,
 * since the event itself tells its new status.
 */
@Component
class ProductDiscontinuedOutboxEventMapper extends ProductEventMapper<ProductDiscontinued> {

	ProductDiscontinuedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<ProductDiscontinued> eventType() {
		return ProductDiscontinued.class;
	}

	@Override
	protected String type() {
		return "product.discontinued.v1";
	}

	@Override
	protected Object payload(ProductDiscontinued discontinued) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("productId", discontinued.productId().value());
		payload.put("occurredAt", discontinued.occurredAt());
		return payload;
	}

}

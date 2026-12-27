package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * Builds the response of a product from the aggregate, so that every controller answers a product in
 * the same way. The version is not converted: it travels in the {@code ETag} header (ADR-0048).
 */
public final class ProductResponseAssembler {

	private ProductResponseAssembler() {
	}

	public static ProductResponse toResponse(Product product) {
		Objects.requireNonNull(product, "product must not be null");
		return new ProductResponse(product.id().value(), product.name().value(), product.description().value(),
				MoneyResponse.of(product.price()), product.status().name(), product.createdAt().value(),
				product.updatedAt().value());
	}

}

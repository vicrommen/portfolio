package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * Builds the response that a buyer reads of an available product from the aggregate (ADR-0049). It does
 * not check the status: the use case only returns available products.
 */
public final class AvailableProductResponseAssembler {

	private AvailableProductResponseAssembler() {
	}

	public static AvailableProductResponse toResponse(Product product) {
		Objects.requireNonNull(product, "product must not be null");
		return new AvailableProductResponse(product.id().value(), product.name().value(),
				product.description().value(), MoneyResponse.of(product.price()));
	}

}

package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.create;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Body of the request that creates a product. Nothing is validated here: missing parts are kept as
 * {@code null}, for the domain to reject (ADR-0043).
 */
public record CreateProductRequest(String name, String description, MoneyRequest price) {

	private static final MoneyRequest EMPTY_PRICE = new MoneyRequest(null, null);

	/** The price, or one with every part missing if it was not sent, for the domain to reject. */
	MoneyRequest priceOrEmpty() {
		return price == null ? EMPTY_PRICE : price;
	}

}

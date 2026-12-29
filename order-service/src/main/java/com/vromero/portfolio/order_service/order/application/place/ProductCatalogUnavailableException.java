package com.vromero.portfolio.order_service.order.application.place;

import com.vromero.portfolio.shared_kernel.application.TemporarilyUnavailableException;

/**
 * The {@link ProductCatalog} cannot answer now: it cannot be reached, or it fails. It is a temporary
 * situation, not an error of the order, so the same order can be placed again later.
 */
public class ProductCatalogUnavailableException extends TemporarilyUnavailableException {

	public static final String CODE = "product-catalog.unavailable";

	public ProductCatalogUnavailableException(Throwable cause) {
		super(CODE, "The product catalog is not available now, so the order was not placed: retry it later", cause);
	}

}

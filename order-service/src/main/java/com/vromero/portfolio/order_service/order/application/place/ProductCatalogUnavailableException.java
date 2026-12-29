package com.vromero.portfolio.order_service.order.application.place;

/**
 * The {@link ProductCatalog} cannot answer now: it cannot be reached, or it fails. It is a temporary
 * situation, not an error of the order, so the same order can be placed again later.
 */
public class ProductCatalogUnavailableException extends RuntimeException {

	public ProductCatalogUnavailableException(Throwable cause) {
		super("The product catalog is not available", cause);
	}

}

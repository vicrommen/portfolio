package com.vromero.portfolio.catalog_service.product.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;

/**
 * A product was withdrawn from the catalog. The event itself tells its new status.
 */
public record ProductDiscontinued(ProductId productId, Instant occurredAt) implements ProductEvent {

	public ProductDiscontinued {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given product having been discontinued, which happened when it was last updated. */
	public static ProductDiscontinued of(Product product) {
		return new ProductDiscontinued(product.id(), product.updatedAt().value());
	}

}

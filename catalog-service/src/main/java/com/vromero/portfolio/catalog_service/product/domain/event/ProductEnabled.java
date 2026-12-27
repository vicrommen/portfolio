package com.vromero.portfolio.catalog_service.product.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;

/**
 * A discontinued product became available again. The event itself tells its new status.
 */
public record ProductEnabled(ProductId productId, Instant occurredAt) implements ProductEvent {

	public ProductEnabled {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given product having been enabled, which happened when it was last updated. */
	public static ProductEnabled of(Product product) {
		return new ProductEnabled(product.id(), product.updatedAt().value());
	}

}

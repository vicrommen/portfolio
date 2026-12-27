package com.vromero.portfolio.catalog_service.product.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;

/**
 * The data of a product changed. It carries its name, description and price after the change, whichever
 * of them changed.
 */
public record ProductUpdated(ProductId productId, ProductName name, Description description, Price price,
		Instant occurredAt) implements ProductEvent {

	public ProductUpdated {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(name, "name must not be null");
		Objects.requireNonNull(description, "description must not be null");
		Objects.requireNonNull(price, "price must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given product having been updated, which happened when it was last updated. */
	public static ProductUpdated of(Product product) {
		return new ProductUpdated(product.id(), product.name(), product.description(), product.price(),
				product.updatedAt().value());
	}

}

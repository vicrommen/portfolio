package com.vromero.portfolio.catalog_service.product.domain.event;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;

/**
 * The data of a product changed. It carries only the parts that changed, with their new values: the name,
 * the description and the price are empty when they did not change. A price that changed is carried
 * whole, also when only its amount or its currency is new.
 */
public record ProductUpdated(ProductId productId, Optional<ProductName> name, Optional<Description> description,
		Optional<Price> price, Instant occurredAt) implements ProductEvent {

	public ProductUpdated {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(name, "name must not be null");
		Objects.requireNonNull(description, "description must not be null");
		Objects.requireNonNull(price, "price must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/**
	 * The event of a product having been updated, from its state before and after the change. It happened
	 * when the product was last updated.
	 */
	public static ProductUpdated of(Product before, Product after) {
		return new ProductUpdated(after.id(), changed(before.name(), after.name()),
				changed(before.description(), after.description()), changed(before.price(), after.price()),
				after.updatedAt().value());
	}

	/** The new value of a part, or empty if it did not change. */
	private static <T> Optional<T> changed(T before, T after) {
		return after.equals(before) ? Optional.empty() : Optional.of(after);
	}

}

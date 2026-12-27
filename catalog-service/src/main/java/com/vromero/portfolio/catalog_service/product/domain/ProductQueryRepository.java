package com.vromero.portfolio.catalog_service.product.domain;

import java.util.Optional;

/**
 * Read port for {@link Product} aggregates (ADR-0035). Implemented in infrastructure. Writes go
 * through {@link ProductRepository}.
 */
public interface ProductQueryRepository {

	/**
	 * The product with that id, whatever its status, rebuilt from persistence with its stored version and
	 * without events, or empty if it is not stored.
	 */
	Optional<Product> findById(ProductId id);

}

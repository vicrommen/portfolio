package com.vromero.portfolio.catalog_service.product.domain;

/**
 * Write port for {@link Product} aggregates (ADR-0035). Implemented in infrastructure. Reads go
 * through {@link ProductQueryRepository}.
 */
public interface ProductRepository {

	/**
	 * Stores the product and returns it as stored, with its new version (ADR-0036). A product without a
	 * version is stored as a new one; any other product replaces the stored one.
	 * <p>
	 * If the product is not at its stored version (another operation changed it since it was loaded, a
	 * product with the same id is already stored while this one has no version, or it is not stored while
	 * this one has a version), it fails with the exception of the persistence technology.
	 */
	Product save(Product product);

}

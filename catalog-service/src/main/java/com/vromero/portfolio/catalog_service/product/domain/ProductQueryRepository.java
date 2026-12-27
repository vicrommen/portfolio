package com.vromero.portfolio.catalog_service.product.domain;

import java.util.Optional;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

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

	/**
	 * The page of products that meet every filter of the criteria, sorted by its sorts and then by id
	 * (ADR-0039), whatever their status unless a filter restricts it. Each product is rebuilt with its
	 * stored version and without events. The criteria has already been accepted by the white list of its
	 * search (ADR-0062), so its fields are searchable and its values valid; they are named as the parts of
	 * the product ({@code id}, {@code name}, {@code priceAmount}, {@code priceCurrency}, {@code status},
	 * {@code createdAt}, {@code updatedAt}).
	 * <p>
	 * Amounts are compared and sorted as numbers, whatever their currency: only a filter on
	 * {@code priceCurrency} keeps prices in different currencies apart.
	 */
	Page<Product> search(ValidatedCriteria criteria);

}

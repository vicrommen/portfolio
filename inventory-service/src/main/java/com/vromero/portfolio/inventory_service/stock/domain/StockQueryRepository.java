package com.vromero.portfolio.inventory_service.stock.domain;

import java.util.Optional;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

/**
 * Read port for {@link Stock} aggregates (ADR-0035). Implemented in infrastructure. Writes go through
 * {@link StockRepository}.
 */
public interface StockQueryRepository {

	/**
	 * The stock of the product, rebuilt from persistence with its stored version and without events, or
	 * empty if the product has no stored stock.
	 */
	Optional<Stock> findById(ProductId id);

	/**
	 * The page of stocks that meet every filter of the criteria, sorted by its sorts and then by the id
	 * of the product (ADR-0039). Each stock is rebuilt with its stored version and without events. The
	 * criteria has already been accepted by the white list of its search (ADR-0062), so its fields are
	 * searchable and its values valid; they are named as the parts of the stock ({@code productId},
	 * {@code productName}, {@code quantity}, {@code createdAt}, {@code updatedAt}).
	 */
	Page<Stock> search(ValidatedCriteria criteria);

}

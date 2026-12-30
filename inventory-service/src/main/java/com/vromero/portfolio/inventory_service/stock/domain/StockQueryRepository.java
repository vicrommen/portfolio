package com.vromero.portfolio.inventory_service.stock.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;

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
	 * The stocks of the products, sorted by the id of the product and locked until the transaction of the
	 * caller ends, to change them (inventory ADR-0006): another transaction that asks for any of them here
	 * waits, and then gets it as the first one left it. Products without a stored stock are left out.
	 * <p>
	 * The stocks are always locked in the same order, so two transactions that ask for the same products
	 * never block each other. It fails if the caller has no transaction, since nothing would be locked.
	 */
	List<Stock> findByIdsForUpdate(Set<ProductId> ids);

	/**
	 * The page of stocks that meet every filter of the criteria, sorted by its sorts and then by the id
	 * of the product (ADR-0039). Each stock is rebuilt with its stored version and without events. The
	 * criteria has already been accepted by the white list of its search (ADR-0062), so its fields are
	 * searchable and its values valid; they are named as the parts of the stock ({@code productId},
	 * {@code productName}, {@code quantity}, {@code createdAt}, {@code updatedAt}), except {@code quantity},
	 * which is the units available ({@link Stock#available}), without the reserved ones.
	 */
	Page<Stock> search(ValidatedCriteria criteria);

}

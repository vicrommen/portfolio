package com.vromero.portfolio.inventory_service.stock.domain.movement;

import java.util.Optional;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

/**
 * Read port for {@link StockMovement} entities, stored apart from their stock. Implemented in
 * infrastructure. Writes go through {@link StockMovementRepository}.
 */
public interface StockMovementQueryRepository {

	/** The movement with that id, or empty if it is not stored. */
	Optional<StockMovement> findById(StockMovementId id);

	/**
	 * The page of movements of the product that meet every filter of the criteria, sorted by its sorts
	 * and then by id (ADR-0039). Movements only make sense within their product, so they are never
	 * searched without it. The criteria has already been accepted by the white list of its search
	 * (ADR-0062), so its fields are searchable and its values valid; they are named as the parts of the
	 * movement ({@code change}, {@code createdAt}).
	 */
	Page<StockMovement> search(ProductId productId, ValidatedCriteria criteria);

}

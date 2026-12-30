package com.vromero.portfolio.inventory_service.stock.domain.movement;

import java.util.List;

/**
 * Write port for {@link StockMovement} entities, stored apart from their stock. Implemented in
 * infrastructure. Reads go through {@link StockMovementQueryRepository}.
 */
public interface StockMovementRepository {

	/** Stores a single movement, as {@link #saveAll} does. */
	default StockMovement save(StockMovement movement) {
		return saveAll(List.of(movement)).getFirst();
	}

	/**
	 * Stores the movements, all of them or none, and returns them as stored, with their new versions (ADR-0036)
	 * and in the same order. A movement without a version is stored as a new one; any other movement replaces
	 * the stored one.
	 * <p>
	 * If any movement is not at its stored version (it was confirmed or cancelled since it was loaded, or a
	 * movement of the same product with the same id is already stored while this one has no version), the stored
	 * one is kept as it is and it fails with the exception of the persistence technology. So it does if its
	 * product has no stored stock.
	 */
	List<StockMovement> saveAll(List<StockMovement> movements);

}

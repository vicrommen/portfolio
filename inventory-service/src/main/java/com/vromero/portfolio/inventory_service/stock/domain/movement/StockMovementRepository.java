package com.vromero.portfolio.inventory_service.stock.domain.movement;

/**
 * Write port for {@link StockMovement} entities, stored apart from their stock. Implemented in
 * infrastructure. Reads go through {@link StockMovementQueryRepository}.
 */
public interface StockMovementRepository {

	/**
	 * Stores the movement and returns it as stored, with its new version (ADR-0036). A movement without a
	 * version is stored as a new one; any other movement replaces the stored one.
	 * <p>
	 * If the movement is not at its stored version (it was confirmed or cancelled since it was loaded, or a
	 * movement of the same product with the same id is already stored while this one has no version), the stored
	 * one is kept as it is and it fails with the exception of the persistence technology. So it does if its
	 * product has no stored stock.
	 */
	StockMovement save(StockMovement movement);

}

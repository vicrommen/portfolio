package com.vromero.portfolio.inventory_service.stock.domain.movement;

/**
 * Write port for {@link StockMovement} entities, stored apart from their stock. Implemented in
 * infrastructure. Reads go through {@link StockMovementQueryRepository}.
 */
public interface StockMovementRepository {

	/**
	 * Stores a new movement. A movement never changes, so it is only inserted: it returns nothing,
	 * since the stored movement is the given one.
	 * <p>
	 * If a movement of the same product with the same id is already stored, which is kept as it is, or its product has no
	 * stored stock, it fails with the exception of the persistence technology.
	 */
	void save(StockMovement movement);

}

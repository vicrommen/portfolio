package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;

/**
 * Translates a {@link StockMovement} to its {@link StockMovementEntity} and back (ADR-0037).
 * <p>
 * The movement is rebuilt through its canonical constructor and the factory methods of its value
 * objects, so every invariant is validated again when it is loaded: stored data that is not a valid
 * movement (for example, a change of zero units) fails instead of entering the domain.
 */
final class StockMovementMapper {

	private StockMovementMapper() {
	}

	static StockMovementEntity toEntity(StockMovement movement) {
		return new StockMovementEntity(movement.id().value(), movement.productId().value(),
				movement.change().value(), movement.createdAt().value());
	}

	static StockMovement toDomain(StockMovementEntity entity) {
		return new StockMovement(StockMovementId.of(entity.getId()), ProductId.of(entity.getProductId()),
				QuantityChange.of(entity.getChange()), CreatedAt.restore(entity.getCreatedAt()));
	}

}

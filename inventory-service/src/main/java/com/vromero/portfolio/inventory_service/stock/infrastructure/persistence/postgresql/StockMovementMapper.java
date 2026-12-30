package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Translates a {@link StockMovement} to its {@link StockMovementEntity} and back (ADR-0037).
 * <p>
 * The movement is rebuilt through its canonical constructor and the factory methods of its value
 * objects, so every invariant is validated again when it is loaded: stored data that is not a valid
 * movement (for example, a change of zero units) fails instead of entering the domain.
 * <p>
 * The version is mapped as it is: a movement that has never been stored has none, and neither has its entity, so
 * it is inserted as a new one.
 */
final class StockMovementMapper {

	private StockMovementMapper() {
	}

	static StockMovementEntity toEntity(StockMovement movement) {
		StockMovementEntityId id = new StockMovementEntityId(movement.productId().value(), movement.id().value());
		return new StockMovementEntity(id, movement.change().value(), movement.status().name(),
				movement.createdAt().value(), movement.updatedAt().value(),
				ValueUtils.ofNullable(movement.version(), Version::value));
	}

	static StockMovement toDomain(StockMovementEntity entity) {
		return new StockMovement(StockMovementId.of(entity.getId().movementId()),
				ProductId.of(entity.getId().productId()), QuantityChange.of(entity.getChange()),
				StockMovementStatus.valueOf(entity.getStatus()), CreatedAt.restore(entity.getCreatedAt()),
				UpdatedAt.restore(entity.getUpdatedAt()), Version.of(entity.getVersion()));
	}

}

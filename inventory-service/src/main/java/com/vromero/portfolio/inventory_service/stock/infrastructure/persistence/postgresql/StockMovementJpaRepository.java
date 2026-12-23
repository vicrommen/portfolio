package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Spring Data access to {@link StockMovementEntity}. A detail of the PostgreSQL adapters: the application
 * layer never uses it (ADR-0035).
 */
interface StockMovementJpaRepository extends JpaRepository<StockMovementEntity, StockMovementEntityId> {

	/** The movements of those products with that id, found by the primary key. */
	@Query("select m from StockMovementEntity m where m.id.productId in :productIds and m.id.movementId = :movementId")
	List<StockMovementEntity> findByIds(Collection<UUID> productIds, UUID movementId);

}

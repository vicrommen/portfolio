package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

/**
 * Spring Data access to {@link AdjustmentEntity}. A detail of the PostgreSQL adapters: the application layer
 * never uses it (ADR-0035).
 */
interface AdjustmentJpaRepository extends JpaRepository<AdjustmentEntity, UUID> {

	/** The adjustment with its changes and the rows of their stocks. */
	@Query("select a from AdjustmentEntity a join fetch a.changes c join fetch c.stock where a.id = :id")
	Optional<AdjustmentEntity> findWithStocksById(UUID id);

	/** The adjustment with its changes, with its row locked. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from AdjustmentEntity a join fetch a.changes where a.id = :id")
	Optional<AdjustmentEntity> findByIdForUpdate(UUID id);

}

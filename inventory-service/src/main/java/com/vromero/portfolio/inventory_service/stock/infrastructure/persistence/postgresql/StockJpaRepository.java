package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

/**
 * Spring Data access to {@link StockEntity}. A detail of the PostgreSQL adapters: the application
 * layer never uses it (ADR-0035).
 */
interface StockJpaRepository extends JpaRepository<StockEntity, UUID> {

	/**
	 * The stocks with those ids, with their rows locked. They are locked in the order of their ids, so
	 * that two transactions never wait for each other.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	List<StockEntity> findByIdInOrderById(Collection<UUID> ids);

}

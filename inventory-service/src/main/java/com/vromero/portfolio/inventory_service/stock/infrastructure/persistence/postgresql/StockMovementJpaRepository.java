package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data access to {@link StockMovementEntity}. A detail of the PostgreSQL adapters: the application
 * layer never uses it (ADR-0035).
 */
interface StockMovementJpaRepository extends JpaRepository<StockMovementEntity, UUID> {
}

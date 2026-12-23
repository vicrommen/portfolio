package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link StockMovementRepository} write port (ADR-0035). It flushes the
 * insert, so a movement that is rejected by the database fails here, not when the transaction ends.
 */
@Repository
class PostgreSqlStockMovementRepository implements StockMovementRepository {

	private final StockMovementJpaRepository stockMovementJpaRepository;

	PostgreSqlStockMovementRepository(StockMovementJpaRepository stockMovementJpaRepository) {
		this.stockMovementJpaRepository = stockMovementJpaRepository;
	}

	@Override
	@Transactional
	public void save(StockMovement movement) {
		stockMovementJpaRepository.saveAndFlush(StockMovementMapper.toEntity(movement));
	}

}

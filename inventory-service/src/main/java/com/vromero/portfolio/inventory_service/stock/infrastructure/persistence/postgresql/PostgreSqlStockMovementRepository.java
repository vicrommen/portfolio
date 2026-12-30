package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link StockMovementRepository} write port (ADR-0035). It flushes the
 * changes, so the returned movements have their new versions, and one that is rejected by the database fails here, not
 * when the transaction ends.
 */
@Repository
class PostgreSqlStockMovementRepository implements StockMovementRepository {

	private final StockMovementJpaRepository stockMovementJpaRepository;

	PostgreSqlStockMovementRepository(StockMovementJpaRepository stockMovementJpaRepository) {
		this.stockMovementJpaRepository = stockMovementJpaRepository;
	}

	@Override
	@Transactional
	public List<StockMovement> saveAll(List<StockMovement> movements) {
		List<StockMovementEntity> entities = movements.stream().map(StockMovementMapper::toEntity).toList();
		return stockMovementJpaRepository.saveAllAndFlush(entities).stream().map(StockMovementMapper::toDomain).toList();
	}

}

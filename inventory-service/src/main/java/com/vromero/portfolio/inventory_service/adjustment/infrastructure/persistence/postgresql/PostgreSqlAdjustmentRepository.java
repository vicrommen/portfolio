package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentRepository;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql.StockEntity;

import jakarta.persistence.EntityManager;

/**
 * PostgreSQL (JPA) adapter of the {@link AdjustmentRepository} write port (ADR-0035).
 */
@Repository
class PostgreSqlAdjustmentRepository implements AdjustmentRepository {

	private final AdjustmentJpaRepository adjustmentJpaRepository;
	private final EntityManager entityManager;

	PostgreSqlAdjustmentRepository(AdjustmentJpaRepository adjustmentJpaRepository, EntityManager entityManager) {
		this.adjustmentJpaRepository = adjustmentJpaRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Adjustment save(Adjustment adjustment) {
		adjustment.stocks().forEach(stock -> updateUnits(stock, adjustment.updatedAt()));
		AdjustmentEntity entity = AdjustmentMapper.toEntity(adjustment, this::rowOf);
		return AdjustmentMapper.toDomain(adjustmentJpaRepository.saveAndFlush(entity));
	}

	/**
	 * Changes the units of the stock in its row. There is no call to save it: Hibernate tracks the row since it
	 * was loaded, so the flush updates it, together with those of the other stocks.
	 */
	private void updateUnits(AdjustedStock stock, UpdatedAt updatedAt) {
		rowOf(stock.productId()).changeUnits(stock.quantity().value(), stock.reserved().value(), updatedAt.value());
	}

	/** The row of the stock of the product. It was loaded when it was locked, so this does not query the database. */
	private StockEntity rowOf(ProductId productId) {
		return entityManager.find(StockEntity.class, productId.value());
	}

}

package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link AdjustmentQueryRepository} read port (ADR-0035).
 */
@Repository
class PostgreSqlAdjustmentQueryRepository implements AdjustmentQueryRepository {

	private final AdjustmentJpaRepository adjustmentJpaRepository;
	private final StockQueryRepository stockQueryRepository;

	PostgreSqlAdjustmentQueryRepository(AdjustmentJpaRepository adjustmentJpaRepository,
			StockQueryRepository stockQueryRepository) {
		this.adjustmentJpaRepository = adjustmentJpaRepository;
		this.stockQueryRepository = stockQueryRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Adjustment> findById(AdjustmentId id) {
		return adjustmentJpaRepository.findWithStocksById(id.value()).map(AdjustmentMapper::toDomain);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Optional<Adjustment> findByIdForUpdate(AdjustmentId id) {
		Optional<AdjustmentEntity> adjustment = adjustmentJpaRepository.findByIdForUpdate(id.value());
		adjustment.ifPresent(this::lockStocks);
		return adjustment.map(AdjustmentMapper::toDomain);
	}

	/** Locks the stocks of the adjustment, which loads their rows: the changes of the adjustment refer to them. */
	private void lockStocks(AdjustmentEntity adjustment) {
		stockQueryRepository.findByIdsForUpdate(adjustment.getChanges().stream()
				.map(change -> ProductId.of(change.getId().productId()))
				.collect(Collectors.toSet()));
	}

}

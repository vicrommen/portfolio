package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link StockRepository} write port (ADR-0035).
 */
@Repository
class PostgreSqlStockRepository implements StockRepository {

	private final StockJpaRepository stockJpaRepository;

	PostgreSqlStockRepository(StockJpaRepository stockJpaRepository) {
		this.stockJpaRepository = stockJpaRepository;
	}

	@Override
	@Transactional
	public Stock save(Stock stock) {
		StockEntity saved = stockJpaRepository.saveAndFlush(StockMapper.toEntity(stock));
		return StockMapper.toDomain(saved);
	}

	@Override
	@Transactional
	public Optional<Stock> saveIfAbsent(Stock stock) {
		int inserted = stockJpaRepository.insertIfAbsent(StockMapper.toEntity(stock));
		if (inserted == 0) {
			return Optional.empty();
		}
		return stockJpaRepository.findById(stock.id().value()).map(StockMapper::toDomain);
	}

}

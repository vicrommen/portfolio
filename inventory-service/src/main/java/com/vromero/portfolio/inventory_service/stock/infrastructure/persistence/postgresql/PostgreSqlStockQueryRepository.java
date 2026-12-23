package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlQuery;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * PostgreSQL (JPA) adapter of the {@link StockQueryRepository} read port (ADR-0035). Searches, already
 * accepted by their white list, are translated to HQL by {@link StockHqlCriteriaTranslator}.
 */
@Repository
class PostgreSqlStockQueryRepository implements StockQueryRepository {

	private static final StockHqlCriteriaTranslator TRANSLATOR = new StockHqlCriteriaTranslator();

	private final StockJpaRepository stockJpaRepository;
	private final EntityManager entityManager;

	PostgreSqlStockQueryRepository(StockJpaRepository stockJpaRepository, EntityManager entityManager) {
		this.stockJpaRepository = stockJpaRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Stock> findById(ProductId id) {
		return stockJpaRepository.findById(id.value()).map(StockMapper::toDomain);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public List<Stock> findByIdsForUpdate(Set<ProductId> ids) {
		List<UUID> values = ids.stream().map(ProductId::value).toList();
		return stockJpaRepository.findByIdInOrderById(values).stream().map(StockMapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Stock> search(ValidatedCriteria criteria) {
		HqlQuery query = TRANSLATOR.translate(criteria);
		TypedQuery<StockEntity> select = entityManager.createQuery(query.select(), StockEntity.class)
				.setFirstResult(query.firstResult())
				.setMaxResults(query.maxResults());
		TypedQuery<Long> count = entityManager.createQuery(query.count(), Long.class);
		query.parameters().forEach((name, value) -> {
			select.setParameter(name, value);
			count.setParameter(name, value);
		});
		List<Stock> items = select.getResultList().stream().map(StockMapper::toDomain).toList();
		return Page.of(items, criteria.page(), criteria.size(), count.getSingleResult());
	}

}

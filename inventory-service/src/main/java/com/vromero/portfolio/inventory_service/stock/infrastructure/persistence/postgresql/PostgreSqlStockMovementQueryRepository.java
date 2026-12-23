package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlQuery;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * PostgreSQL (JPA) adapter of the {@link StockMovementQueryRepository} read port (ADR-0035). Searches,
 * already accepted by their white list, are translated to HQL by
 * {@link StockMovementHqlCriteriaTranslator}, always with a filter by the product added.
 */
@Repository
class PostgreSqlStockMovementQueryRepository implements StockMovementQueryRepository {

	private static final StockMovementHqlCriteriaTranslator TRANSLATOR = new StockMovementHqlCriteriaTranslator();
	private static final String PRODUCT_ID = "productId";

	private final StockMovementJpaRepository stockMovementJpaRepository;
	private final EntityManager entityManager;

	PostgreSqlStockMovementQueryRepository(StockMovementJpaRepository stockMovementJpaRepository,
			EntityManager entityManager) {
		this.stockMovementJpaRepository = stockMovementJpaRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<StockMovement> findById(StockMovementId id) {
		return stockMovementJpaRepository.findById(id.value()).map(StockMovementMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<StockMovement> search(ProductId productId, ValidatedCriteria criteria) {
		ValidatedFilter ofTheProduct = ValidatedFilter.of(PRODUCT_ID, FilterOperator.EQ, productId);
		HqlQuery query = TRANSLATOR.translate(criteria.add(ofTheProduct));
		TypedQuery<StockMovementEntity> select = entityManager.createQuery(query.select(), StockMovementEntity.class)
				.setFirstResult(query.firstResult())
				.setMaxResults(query.maxResults());
		TypedQuery<Long> count = entityManager.createQuery(query.count(), Long.class);
		query.parameters().forEach((name, value) -> {
			select.setParameter(name, value);
			count.setParameter(name, value);
		});
		List<StockMovement> items = select.getResultList().stream().map(StockMovementMapper::toDomain).toList();
		return Page.of(items, criteria.page(), criteria.size(), count.getSingleResult());
	}

}

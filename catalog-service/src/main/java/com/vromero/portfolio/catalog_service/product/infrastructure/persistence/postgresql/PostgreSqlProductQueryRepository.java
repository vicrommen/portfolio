package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlQuery;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * PostgreSQL (JPA) adapter of the {@link ProductQueryRepository} read port (ADR-0035). Searches,
 * already accepted by their white list, are translated to HQL by {@link ProductHqlCriteriaTranslator}.
 */
@Repository
class PostgreSqlProductQueryRepository implements ProductQueryRepository {

	private static final ProductHqlCriteriaTranslator TRANSLATOR = new ProductHqlCriteriaTranslator();

	private final ProductJpaRepository productJpaRepository;
	private final EntityManager entityManager;

	PostgreSqlProductQueryRepository(ProductJpaRepository productJpaRepository, EntityManager entityManager) {
		this.productJpaRepository = productJpaRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Product> findById(ProductId id) {
		return productJpaRepository.findById(id.value()).map(ProductMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Product> search(ValidatedCriteria criteria) {
		HqlQuery query = TRANSLATOR.translate(criteria);
		TypedQuery<ProductEntity> select = entityManager.createQuery(query.select(), ProductEntity.class)
				.setFirstResult(query.firstResult())
				.setMaxResults(query.maxResults());
		TypedQuery<Long> count = entityManager.createQuery(query.count(), Long.class);
		query.parameters().forEach((name, value) -> {
			select.setParameter(name, value);
			count.setParameter(name, value);
		});
		List<Product> items = select.getResultList().stream().map(ProductMapper::toDomain).toList();
		return Page.of(items, criteria.page(), criteria.size(), count.getSingleResult());
	}

}

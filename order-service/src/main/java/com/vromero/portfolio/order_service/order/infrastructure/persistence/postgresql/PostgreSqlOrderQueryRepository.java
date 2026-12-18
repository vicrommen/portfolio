package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlQuery;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlSearch;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * PostgreSQL (JPA) adapter of the {@link OrderQueryRepository} read port (ADR-0035). Searches, already
 * accepted by their white list, are translated to HQL on the attributes of {@link OrderEntity} with
 * the same names as their fields.
 */
@Repository
class PostgreSqlOrderQueryRepository implements OrderQueryRepository {

	private static final HqlSearch SEARCH = HqlSearch.of("OrderEntity", "o");

	private final OrderJpaRepository orderJpaRepository;
	private final EntityManager entityManager;

	PostgreSqlOrderQueryRepository(OrderJpaRepository orderJpaRepository, EntityManager entityManager) {
		this.orderJpaRepository = orderJpaRepository;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Order> findById(OrderId id) {
		return orderJpaRepository.findById(id.value()).map(OrderMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Order> search(ValidatedCriteria criteria) {
		HqlQuery query = SEARCH.translate(criteria);
		TypedQuery<OrderEntity> select = entityManager.createQuery(query.select(), OrderEntity.class)
				.setFirstResult(query.firstResult())
				.setMaxResults(query.maxResults());
		TypedQuery<Long> count = entityManager.createQuery(query.count(), Long.class);
		query.parameters().forEach((name, value) -> {
			select.setParameter(name, value);
			count.setParameter(name, value);
		});
		List<Order> items = select.getResultList().stream().map(OrderMapper::toDomain).toList();
		return Page.of(items, criteria.page(), criteria.size(), count.getSingleResult());
	}

}

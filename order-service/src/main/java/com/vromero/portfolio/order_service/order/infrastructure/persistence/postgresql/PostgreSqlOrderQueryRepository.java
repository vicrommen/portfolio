package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link OrderQueryRepository} read port (ADR-0035).
 */
@Repository
class PostgreSqlOrderQueryRepository implements OrderQueryRepository {

	private final OrderJpaRepository orderJpaRepository;

	PostgreSqlOrderQueryRepository(OrderJpaRepository orderJpaRepository) {
		this.orderJpaRepository = orderJpaRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Order> findById(OrderId id) {
		return orderJpaRepository.findById(id.value()).map(OrderMapper::toDomain);
	}

}

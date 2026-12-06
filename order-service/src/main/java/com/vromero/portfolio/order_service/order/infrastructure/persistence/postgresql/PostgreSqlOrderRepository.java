package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link OrderRepository} write port (ADR-0035).
 */
@Repository
class PostgreSqlOrderRepository implements OrderRepository {

	private final OrderJpaRepository orderJpaRepository;

	PostgreSqlOrderRepository(OrderJpaRepository orderJpaRepository) {
		this.orderJpaRepository = orderJpaRepository;
	}

	@Override
	@Transactional
	public Order save(Order order) {
		OrderEntity saved = orderJpaRepository.saveAndFlush(OrderMapper.toEntity(order));
		return OrderMapper.toDomain(saved);
	}

}

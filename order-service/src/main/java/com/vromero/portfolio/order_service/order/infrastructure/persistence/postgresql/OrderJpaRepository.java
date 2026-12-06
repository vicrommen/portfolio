package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data access to {@link OrderEntity}. A detail of the PostgreSQL adapters: the application
 * layer never uses it (ADR-0035).
 */
interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {
}

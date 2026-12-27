package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data access to {@link ProductEntity}. A detail of the PostgreSQL adapters: the application
 * layer never uses it (ADR-0041).
 */
interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {
}

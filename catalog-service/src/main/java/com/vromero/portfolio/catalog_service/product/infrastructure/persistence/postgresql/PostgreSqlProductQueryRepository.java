package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link ProductQueryRepository} read port (ADR-0035).
 */
@Repository
class PostgreSqlProductQueryRepository implements ProductQueryRepository {

	private final ProductJpaRepository productJpaRepository;

	PostgreSqlProductQueryRepository(ProductJpaRepository productJpaRepository) {
		this.productJpaRepository = productJpaRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Product> findById(ProductId id) {
		return productJpaRepository.findById(id.value()).map(ProductMapper::toDomain);
	}

}

package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;

/**
 * PostgreSQL (JPA) adapter of the {@link ProductRepository} write port (ADR-0035).
 */
@Repository
class PostgreSqlProductRepository implements ProductRepository {

	private final ProductJpaRepository productJpaRepository;

	PostgreSqlProductRepository(ProductJpaRepository productJpaRepository) {
		this.productJpaRepository = productJpaRepository;
	}

	@Override
	@Transactional
	public Product save(Product product) {
		ProductEntity saved = productJpaRepository.saveAndFlush(ProductMapper.toEntity(product));
		return ProductMapper.toDomain(saved);
	}

}

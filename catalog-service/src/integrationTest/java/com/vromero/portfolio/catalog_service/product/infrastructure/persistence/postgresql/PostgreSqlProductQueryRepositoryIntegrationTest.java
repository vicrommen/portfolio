package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.catalog_service.AbstractIntegrationTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;

class PostgreSqlProductQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private ProductQueryRepository productQueryRepository;

	@Autowired
	private ProductRepository productRepository;

	@Test
	void findsAStoredProduct() {
		// Given a stored product, among others
		Product saved = store(ProductMother.random());
		store(ProductMother.random());

		// When it is searched by its id
		Optional<Product> found = productQueryRepository.findById(saved.id());

		// Then it is found as it was stored, with its version
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsADiscontinuedProduct() {
		// Given a stored product that is discontinued
		Product saved = store(ProductMother.discontinued());

		// When it is searched by its id
		Optional<Product> found = productQueryRepository.findById(saved.id());

		// Then it is found too
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsNothingForAnIdThatIsNotStored() {
		// When a product that is not stored is searched
		Optional<Product> found = productQueryRepository.findById(ProductIdMother.random());

		// Then nothing is found
		assertThat(found).isEmpty();
	}

	private Product store(Product product) {
		return productRepository.save(ProductMother.withVersion(product, null));
	}

}

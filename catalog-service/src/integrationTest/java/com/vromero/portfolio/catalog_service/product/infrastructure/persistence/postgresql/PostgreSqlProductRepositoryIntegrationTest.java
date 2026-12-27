package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameState;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertCreatedFrom;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import com.vromero.portfolio.catalog_service.AbstractIntegrationTest;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class PostgreSqlProductRepositoryIntegrationTest extends AbstractIntegrationTest {

	private final Clock clock = InstantMother.fixedClock();

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ProductJpaRepository productJpaRepository;

	@Test
	void savesANewProduct() {
		// Given a newly created product, without a version
		Product product = create();

		// When it is saved
		Product saved = productRepository.save(product);

		// Then it is returned with its first version, and stored as it was
		assertCreatedFrom(0, saved.version());
		assertSameState(ProductMother.withVersion(product, saved.version()), saved);
		assertSameState(saved, stored(product));
	}

	@Test
	void savesAChangeAndReturnsTheNewVersion() {
		// Given a stored product
		Product saved = productRepository.save(create());

		// When all its data is updated and it is saved again
		Product changed = update(saved);
		Product updated = productRepository.save(changed);

		// Then it is returned with the next version, and stored with its new data
		assertCreatedFrom(saved.version().value() + 1, updated.version());
		assertSameState(ProductMother.withVersion(changed, updated.version()), updated);
		assertSameState(updated, stored(saved));
	}

	@Test
	void savesADiscontinuedProduct() {
		// Given a stored product
		Product saved = productRepository.save(create());

		// When it is discontinued and saved again
		Product changed = saved.discontinue(saved.version(), clock).value();
		Product discontinued = productRepository.save(changed);

		// Then it is still stored, as discontinued
		assertSameState(ProductMother.withVersion(changed, discontinued.version()), discontinued);
		assertSameState(discontinued, stored(saved));
	}

	@Test
	void rejectsANewProductWhoseIdIsAlreadyStored() {
		// Given a new product that has already been saved
		Product product = create();
		productRepository.save(product);

		// When it is saved again as a new product
		// Then it is rejected by the primary key
		assertThatThrownBy(() -> productRepository.save(product)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void rejectsAProductChangedByAnotherOperation() {
		// Given a stored product, loaded by two operations, that one of them has already changed
		Product saved = productRepository.save(create());
		productRepository.save(update(saved));

		// When the other one saves its own change
		Product outdated = saved.discontinue(saved.version(), clock).value();

		// Then it is rejected as a version conflict
		assertThatThrownBy(() -> productRepository.save(outdated))
				.isInstanceOf(OptimisticLockingFailureException.class);
	}

	@Test
	void rejectsAProductThatIsNotStored() {
		// Given a product with a version that is not stored
		Product product = ProductMother.withVersion(ProductMother.random(), VersionMother.stored());

		// When it is saved
		// Then it is rejected as a version conflict
		assertThatThrownBy(() -> productRepository.save(product))
				.isInstanceOf(OptimisticLockingFailureException.class);
	}

	private Product create() {
		return Product.create(ProductNameMother.random(), DescriptionMother.random(), PriceMother.random(), clock)
				.value();
	}

	private Product update(Product product) {
		return product.update(product.version(), Optional.of(ProductNameMother.other()),
				Optional.of(DescriptionMother.other()), Optional.of(PriceMother.other().amount()),
				Optional.of(PriceMother.other().currency()), clock).value();
	}

	private Product stored(Product product) {
		return ProductMapper.toDomain(productJpaRepository.findById(product.id().value()).orElseThrow());
	}

}

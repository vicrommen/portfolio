package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertRejectedAsZero;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class ProductMapperTest {

	@Test
	void rebuildsAProductWithEveryPart() {
		// Given a stored product, updated after its creation
		Product product = ProductMother.withUpdatedAt(ProductMother.random(),
				UpdatedAtMother.at(InstantMother.now()));

		// When it is mapped to an entity and back
		Product rebuilt = ProductMapper.toDomain(ProductMapper.toEntity(product));

		// Then every part is kept
		assertSameState(product, rebuilt);
	}

	@Test
	void rebuildsADiscontinuedProduct() {
		// Given a discontinued product
		Product product = ProductMother.discontinued();

		// When it is mapped to an entity and back
		Product rebuilt = ProductMapper.toDomain(ProductMapper.toEntity(product));

		// Then it is still discontinued
		assertSameState(product, rebuilt);
	}

	@Test
	void rebuildsAPriceStoredWithMoreDecimalsThanItsCurrency() {
		// Given a product whose price is read with the four decimals of its column
		Product product = ProductMother.random();
		ProductEntity entity = withPriceAmount(ProductMapper.toEntity(product),
				product.price().amount().setScale(4));

		// When it is rebuilt
		Product rebuilt = ProductMapper.toDomain(entity);

		// Then it has the same price
		assertSameState(product, rebuilt);
	}

	@Test
	void keepsTheMissingVersionOfANewProduct() {
		// Given a product that has never been stored, so it has no version
		Product product = ProductMother.withVersion(ProductMother.random(), null);

		// When it is mapped to an entity and back
		ProductEntity entity = ProductMapper.toEntity(product);
		Product rebuilt = ProductMapper.toDomain(entity);

		// Then the entity has no version, so it is inserted as a new one, and neither has the product
		assertThat(entity.getVersion()).isNull();
		assertSameState(product, rebuilt);
	}

	@Test
	void keepsAStoredVersion() {
		// Given a product that has been stored
		Product product = ProductMother.withVersion(ProductMother.random(), VersionMother.stored());

		// When it is mapped to an entity
		ProductEntity entity = ProductMapper.toEntity(product);

		// Then the entity has the same version
		assertThat(entity.getVersion()).isEqualTo(VersionMother.storedValue());
	}

	@Test
	void rejectsAStoredPriceOfZero() {
		// Given a stored product with a price of zero
		ProductEntity entity = withPriceAmount(ProductMapper.toEntity(ProductMother.random()), MoneyMother.zero());

		// When it is rebuilt
		// Then it is rejected because of the price
		assertRejectedAsZero(() -> ProductMapper.toDomain(entity));
	}

	private static ProductEntity withPriceAmount(ProductEntity entity, BigDecimal priceAmount) {
		return new ProductEntity(entity.getId(), entity.getName(), entity.getDescription(), priceAmount,
				entity.getPriceCurrency(), entity.getStatus(), entity.getCreatedAt(), entity.getUpdatedAt(),
				entity.getVersion());
	}

}

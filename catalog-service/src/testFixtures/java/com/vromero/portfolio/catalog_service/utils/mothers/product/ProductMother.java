package com.vromero.portfolio.catalog_service.utils.mothers.product;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.CreatedAt;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

/**
 * Creates {@link Product} instances for tests, rebuilt through the canonical constructor from the
 * mothers of its parts. Each {@code withX} method returns the given product with a single part
 * changed, for scenarios about that part.
 */
public final class ProductMother {

	private ProductMother() {
	}

	/** A stored product, available, created and updated at the same moment. */
	public static Product random() {
		return new Product(ProductIdMother.random(), ProductNameMother.random(), DescriptionMother.random(),
				PriceMother.random(), ProductStatus.AVAILABLE, CreatedAtMother.random(), UpdatedAtMother.random(),
				VersionMother.stored());
	}

	/** A stored product that is no longer in the catalog. */
	public static Product discontinued() {
		return withStatus(random(), ProductStatus.DISCONTINUED);
	}

	/** A stored product with the given values that searches filter and sort by. */
	public static Product withSearchFields(ProductId id, ProductName name, Description description, Price price,
			ProductStatus status, CreatedAt createdAt, UpdatedAt updatedAt) {
		return new Product(id, name, description, price, status, createdAt, updatedAt,
				VersionMother.stored());
	}

	public static Product withId(Product product, ProductId id) {
		return new Product(id, product.name(), product.description(), product.price(),
				product.status(), product.createdAt(), product.updatedAt(), product.version());
	}

	public static Product withName(Product product, ProductName name) {
		return new Product(product.id(), name, product.description(), product.price(),
				product.status(), product.createdAt(), product.updatedAt(), product.version());
	}

	public static Product withDescription(Product product, Description description) {
		return new Product(product.id(), product.name(), description, product.price(),
				product.status(), product.createdAt(), product.updatedAt(), product.version());
	}

	public static Product withPrice(Product product, Price price) {
		return new Product(product.id(), product.name(), product.description(), price,
				product.status(), product.createdAt(), product.updatedAt(), product.version());
	}

	public static Product withStatus(Product product, ProductStatus status) {
		return new Product(product.id(), product.name(), product.description(), product.price(),
				status, product.createdAt(), product.updatedAt(), product.version());
	}

	public static Product withCreatedAt(Product product, CreatedAt createdAt) {
		return new Product(product.id(), product.name(), product.description(), product.price(),
				product.status(), createdAt, product.updatedAt(), product.version());
	}

	public static Product withUpdatedAt(Product product, UpdatedAt updatedAt) {
		return new Product(product.id(), product.name(), product.description(), product.price(),
				product.status(), product.createdAt(), updatedAt, product.version());
	}

	public static Product withVersion(Product product, Version version) {
		return new Product(product.id(), product.name(), product.description(), product.price(),
				product.status(), product.createdAt(), product.updatedAt(), version);
	}

}

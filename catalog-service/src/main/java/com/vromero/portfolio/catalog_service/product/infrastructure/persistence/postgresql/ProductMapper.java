package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.Currency;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.CreatedAt;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Translates a {@link Product} to its {@link ProductEntity} and back (ADR-0037).
 * <p>
 * The product is rebuilt through its canonical constructor and the factory methods of its value
 * objects, so every invariant is validated again when it is loaded: stored data that is not a valid
 * product (for example, a price of zero) fails instead of entering the domain.
 * <p>
 * The version is mapped as it is: a product that has never been stored has none, and neither has its
 * entity, so it is inserted as a new one.
 */
final class ProductMapper {

	private ProductMapper() {
	}

	static ProductEntity toEntity(Product product) {
		return new ProductEntity(product.id().value(), product.name().value(), product.description().value(),
				product.price().amount(), product.price().currency().getCurrencyCode(), product.status().name(),
				product.createdAt().value(), product.updatedAt().value(),
				ValueUtils.ofNullable(product.version(), Version::value));
	}

	static Product toDomain(ProductEntity entity) {
		return new Product(ProductId.of(entity.getId()), ProductName.of(entity.getName()),
				Description.of(entity.getDescription()),
				Price.of(entity.getPriceAmount(), Currency.getInstance(entity.getPriceCurrency())),
				ProductStatus.valueOf(entity.getStatus()), CreatedAt.restore(entity.getCreatedAt()),
				UpdatedAt.restore(entity.getUpdatedAt()), Version.of(entity.getVersion()));
	}

}

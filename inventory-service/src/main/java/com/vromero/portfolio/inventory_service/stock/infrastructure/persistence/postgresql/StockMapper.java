package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Translates a {@link Stock} to its {@link StockEntity} and back (ADR-0037).
 * <p>
 * The stock is rebuilt through its canonical constructor and the factory methods of its value objects,
 * so every invariant is validated again when it is loaded: stored data that is not a valid stock (for
 * example, a negative quantity) fails instead of entering the domain.
 * <p>
 * The version is mapped as it is: a stock that has never been stored has none, and neither has its
 * entity, so it is inserted as a new one.
 */
final class StockMapper {

	private StockMapper() {
	}

	static StockEntity toEntity(Stock stock) {
		return new StockEntity(stock.id().value(), stock.productName().value(), stock.quantity().value(),
				stock.reserved().value(), stock.createdAt().value(), stock.updatedAt().value(),
				ValueUtils.ofNullable(stock.version(), Version::value));
	}

	static Stock toDomain(StockEntity entity) {
		return new Stock(ProductId.of(entity.getId()), ProductName.of(entity.getProductName()),
				Quantity.of(entity.getQuantity()), ReservedQuantity.of(entity.getReserved()),
				CreatedAt.restore(entity.getCreatedAt()), UpdatedAt.restore(entity.getUpdatedAt()),
				Version.of(entity.getVersion()));
	}

}

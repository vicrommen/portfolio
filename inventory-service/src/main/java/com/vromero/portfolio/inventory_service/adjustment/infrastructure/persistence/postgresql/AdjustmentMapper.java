package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatus;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql.StockEntity;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Translates an {@link Adjustment} to its {@link AdjustmentEntity} and back (ADR-0037).
 * <p>
 * The adjustment is rebuilt through its canonical constructor and the factory methods of its value objects, so
 * every invariant is validated again when it is loaded.
 */
final class AdjustmentMapper {

	private AdjustmentMapper() {
	}

	/**
	 * The entity of the adjustment, joined to the rows of its stocks. It does not change the units of those rows.
	 *
	 * @param rows finds the row of the stock of a product: an adjustment does not know the whole stock, so its
	 * row cannot be built from it
	 */
	static AdjustmentEntity toEntity(Adjustment adjustment, Function<ProductId, StockEntity> rows) {
		AdjustmentEntity entity = new AdjustmentEntity(adjustment.id().value(), adjustment.status().name(),
				adjustment.createdAt().value(), adjustment.updatedAt().value(),
				ValueUtils.ofNullable(adjustment.version(), Version::value));
		adjustment.changes()
				.forEach((productId, change) -> entity.addChange(rows.apply(productId), change.value()));
		return entity;
	}

	static Adjustment toDomain(AdjustmentEntity entity) {
		Map<ProductId, QuantityChange> changes = entity.getChanges().stream()
				.collect(Collectors.toMap(change -> ProductId.of(change.getId().productId()),
						change -> QuantityChange.of(change.getChange())));
		List<AdjustedStock> stocks = entity.getChanges().stream()
				.map(change -> toAdjustedStock(change.getStock()))
				.toList();
		return new Adjustment(AdjustmentId.of(entity.getId()), AdjustmentStatus.valueOf(entity.getStatus()), changes,
				stocks, CreatedAt.restore(entity.getCreatedAt()), UpdatedAt.restore(entity.getUpdatedAt()),
				Version.of(entity.getVersion()));
	}

	private static AdjustedStock toAdjustedStock(StockEntity stock) {
		return new AdjustedStock(ProductId.of(stock.getId()), Quantity.of(stock.getQuantity()),
				ReservedQuantity.of(stock.getReserved()));
	}

}

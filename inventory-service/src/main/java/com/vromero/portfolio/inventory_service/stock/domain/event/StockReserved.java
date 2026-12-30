package com.vromero.portfolio.inventory_service.stock.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;

/**
 * Units of a product were reserved in its stock, for a movement that waits for a confirmation. It carries the
 * movement, with its change, and the units reserved after it.
 */
public record StockReserved(ProductId productId, StockMovementId movementId, QuantityChange change,
		ReservedQuantity reserved, Instant occurredAt) implements StockEvent {

	public StockReserved {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(movementId, "movementId must not be null");
		Objects.requireNonNull(change, "change must not be null");
		Objects.requireNonNull(reserved, "reserved must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/**
	 * The event of the units of the given movement having been reserved in the given stock, which happened when
	 * it was last updated. The stock is the one after the reservation, which does not keep the movement.
	 */
	public static StockReserved of(Stock stock, StockMovement movement) {
		return new StockReserved(stock.id(), movement.id(), movement.change(), stock.reserved(),
				stock.updatedAt().value());
	}

}

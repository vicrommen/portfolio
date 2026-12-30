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
 * Reserved units of a product are available again, because their movement was cancelled. It carries the movement,
 * with its change, which will not happen, and the units reserved after it.
 */
public record StockReservationCancelled(ProductId productId, StockMovementId movementId, QuantityChange change,
		ReservedQuantity reserved, Instant occurredAt) implements StockEvent {

	public StockReservationCancelled {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(movementId, "movementId must not be null");
		Objects.requireNonNull(change, "change must not be null");
		Objects.requireNonNull(reserved, "reserved must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/**
	 * The event of the given movement having been cancelled in the given stock, which happened when it was last
	 * updated. The stock is the one after the cancellation, which does not keep the movement.
	 */
	public static StockReservationCancelled of(Stock stock, StockMovement movement) {
		return new StockReservationCancelled(stock.id(), movement.id(), movement.change(), stock.reserved(),
				stock.updatedAt().value());
	}

}

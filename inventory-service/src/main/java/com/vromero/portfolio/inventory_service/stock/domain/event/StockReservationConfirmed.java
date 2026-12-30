package com.vromero.portfolio.inventory_service.stock.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;

/**
 * Reserved units of a product left its stock, because their movement was confirmed. It carries the movement,
 * with its change, and the units in stock and reserved after it.
 */
public record StockReservationConfirmed(ProductId productId, StockMovementId movementId, QuantityChange change,
		Quantity quantity, ReservedQuantity reserved, Instant occurredAt) implements StockEvent {

	public StockReservationConfirmed {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(movementId, "movementId must not be null");
		Objects.requireNonNull(change, "change must not be null");
		Objects.requireNonNull(quantity, "quantity must not be null");
		Objects.requireNonNull(reserved, "reserved must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/**
	 * The event of the given movement having been confirmed in the given stock, which happened when it was last
	 * updated. The stock is the one after the confirmation, which does not keep the movement.
	 */
	public static StockReservationConfirmed of(Stock stock, StockMovement movement) {
		return new StockReservationConfirmed(stock.id(), movement.id(), movement.change(), stock.quantity(),
				stock.reserved(), stock.updatedAt().value());
	}

}

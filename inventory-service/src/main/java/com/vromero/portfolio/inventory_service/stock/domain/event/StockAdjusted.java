package com.vromero.portfolio.inventory_service.stock.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;

/**
 * Units of a product entered or left its stock. It carries the change and the quantity after it.
 */
public record StockAdjusted(ProductId productId, QuantityChange change, Quantity quantity, Instant occurredAt)
		implements StockEvent {

	public StockAdjusted {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(change, "change must not be null");
		Objects.requireNonNull(quantity, "quantity must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/**
	 * The event of the given stock having been adjusted by the given change, which happened when it was
	 * last updated. The stock is the one after the change, which does not keep it.
	 */
	public static StockAdjusted of(Stock stock, QuantityChange change) {
		return new StockAdjusted(stock.id(), change, stock.quantity(), stock.updatedAt().value());
	}

}

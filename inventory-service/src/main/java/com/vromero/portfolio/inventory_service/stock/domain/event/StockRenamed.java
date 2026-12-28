package com.vromero.portfolio.inventory_service.stock.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;

/**
 * The product of a stock has another name. It carries the new one.
 */
public record StockRenamed(ProductId productId, ProductName productName, Instant occurredAt) implements StockEvent {

	public StockRenamed {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(productName, "productName must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given stock having been renamed, which happened when it was last updated. */
	public static StockRenamed of(Stock stock) {
		return new StockRenamed(stock.id(), stock.productName(), stock.updatedAt().value());
	}

}

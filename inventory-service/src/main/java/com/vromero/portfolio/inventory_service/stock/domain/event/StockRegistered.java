package com.vromero.portfolio.inventory_service.stock.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;

/**
 * The stock of a product was registered. It carries the initial state of the stock, so its consumers
 * do not have to query it.
 */
public record StockRegistered(ProductId productId, ProductName productName, Quantity quantity, Instant occurredAt)
		implements StockEvent {

	public StockRegistered {
		Objects.requireNonNull(productId, "productId must not be null");
		Objects.requireNonNull(productName, "productName must not be null");
		Objects.requireNonNull(quantity, "quantity must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given stock having been registered, which happened when it was last updated. */
	public static StockRegistered of(Stock stock) {
		return new StockRegistered(stock.id(), stock.productName(), stock.quantity(), stock.updatedAt().value());
	}

}

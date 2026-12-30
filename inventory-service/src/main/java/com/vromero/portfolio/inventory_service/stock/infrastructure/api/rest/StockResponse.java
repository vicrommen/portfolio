package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import java.time.Instant;
import java.util.UUID;

/**
 * The stock of a product, as answered by the API. It is identified by its product, and its quantity is the units
 * available.
 */
public record StockResponse(UUID productId, String productName, Integer quantity, Instant createdAt,
		Instant updatedAt) {
}

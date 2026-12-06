package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.UUID;

/**
 * Persistence form of an order line, an element of the {@code lines} JSON array of
 * {@link OrderEntity}. Its fields are the JSON keys: renaming one changes the stored JSON, and needs
 * a migration that rewrites the existing rows (ADR-0033).
 */
public record OrderLineJson(UUID productId, String productName, MoneyJson unitPrice, Integer quantity) {
}

package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Primary key of the {@code stock_movements} table: the movements of the same operation share their id,
 * one per product, so a movement is identified by its product and its id.
 */
@Embeddable
record StockMovementEntityId(@Column(name = "product_id") UUID productId, @Column(name = "id") UUID movementId) {
}

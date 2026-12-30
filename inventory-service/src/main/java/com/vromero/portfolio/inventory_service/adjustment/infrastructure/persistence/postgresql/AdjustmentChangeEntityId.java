package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Primary key of the {@code adjustment_changes} table: the adjustment and the product of the stock that it
 * changes.
 */
@Embeddable
record AdjustmentChangeEntityId(
		@Column(name = "adjustment_id") UUID adjustmentId,
		@Column(name = "product_id") UUID productId) {
}

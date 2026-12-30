package com.vromero.portfolio.inventory_service.adjustment.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;

/**
 * An adjustment whose units were reserved was confirmed, so they left the stocks of all its products. It carries
 * the change of each product.
 */
public record AdjustmentConfirmed(AdjustmentId adjustmentId, StockChanges changes, Instant occurredAt)
		implements AdjustmentEvent {

	public AdjustmentConfirmed {
		Objects.requireNonNull(adjustmentId, "adjustmentId must not be null");
		Objects.requireNonNull(changes, "changes must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given adjustment having been confirmed, which happened when it was last updated. */
	public static AdjustmentConfirmed of(Adjustment adjustment) {
		return new AdjustmentConfirmed(adjustment.id(), adjustment.changes(), adjustment.updatedAt().value());
	}

}

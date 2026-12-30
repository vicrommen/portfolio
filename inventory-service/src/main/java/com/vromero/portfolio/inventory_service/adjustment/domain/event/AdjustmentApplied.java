package com.vromero.portfolio.inventory_service.adjustment.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;

/**
 * The units of the stocks of all the products of an adjustment changed at once, without a reservation. It
 * carries the change of each product.
 */
public record AdjustmentApplied(AdjustmentId adjustmentId, StockChanges changes, Instant occurredAt)
		implements AdjustmentEvent {

	public AdjustmentApplied {
		Objects.requireNonNull(adjustmentId, "adjustmentId must not be null");
		Objects.requireNonNull(changes, "changes must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given adjustment having been applied, which happened when it was last updated. */
	public static AdjustmentApplied of(Adjustment adjustment) {
		return new AdjustmentApplied(adjustment.id(), adjustment.changes(), adjustment.updatedAt().value());
	}

}

package com.vromero.portfolio.inventory_service.adjustment.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;

/**
 * An adjustment was cancelled, so its units are available again in the stocks of all its products, whether they
 * were only reserved or had already left. It carries the change of each product, which was not made or was
 * reverted.
 */
public record AdjustmentCancelled(AdjustmentId adjustmentId, StockChanges changes, Instant occurredAt)
		implements AdjustmentEvent {

	public AdjustmentCancelled {
		Objects.requireNonNull(adjustmentId, "adjustmentId must not be null");
		Objects.requireNonNull(changes, "changes must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given adjustment having been cancelled, which happened when it was last updated. */
	public static AdjustmentCancelled of(Adjustment adjustment) {
		return new AdjustmentCancelled(adjustment.id(), adjustment.changes(), adjustment.updatedAt().value());
	}

}

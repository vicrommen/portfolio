package com.vromero.portfolio.inventory_service.adjustment.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.stock.domain.change.StockChanges;

/**
 * The units of an adjustment were reserved in the stocks of all its products, until it is confirmed or
 * cancelled. It carries the change of each product.
 * <p>
 * It does not carry the units that each stock has after it: the events of several adjustments of a product are
 * not published in order, so a consumer could not tell which units are the last ones.
 */
public record AdjustmentReserved(AdjustmentId adjustmentId, StockChanges changes, Instant occurredAt)
		implements AdjustmentEvent {

	public AdjustmentReserved {
		Objects.requireNonNull(adjustmentId, "adjustmentId must not be null");
		Objects.requireNonNull(changes, "changes must not be null");
		Objects.requireNonNull(occurredAt, "occurredAt must not be null");
	}

	/** The event of the given adjustment having been reserved, which happened when it was last updated. */
	public static AdjustmentReserved of(Adjustment adjustment) {
		return new AdjustmentReserved(adjustment.id(), adjustment.changes(), adjustment.updatedAt().value());
	}

}

package com.vromero.portfolio.inventory_service.adjustment.domain.event;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Event emitted by the {@link Adjustment} aggregate. Each event is a record with its own data; the interface is
 * sealed, so a {@code switch} over the events of an adjustment is exhaustive.
 * <p>
 * No event carries the units that each stock has after it: the events of several adjustments of a product are
 * not published in order, so a consumer could not tell which units are the last ones.
 */
public sealed interface AdjustmentEvent extends DomainEvent
		permits AdjustmentApplied, AdjustmentReserved, AdjustmentConfirmed, AdjustmentCancelled {

	/** The adjustment that the event is about. */
	AdjustmentId adjustmentId();

	/** The change of each product of the adjustment. */
	StockChanges changes();

}

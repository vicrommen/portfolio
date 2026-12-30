package com.vromero.portfolio.inventory_service.adjustment.domain.event;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Event emitted by the {@link Adjustment} aggregate. Each event is a record with its own data; the interface is
 * sealed, so a {@code switch} over the events of an adjustment is exhaustive.
 */
public sealed interface AdjustmentEvent extends DomainEvent permits AdjustmentReserved {

	/** The adjustment that the event is about. */
	AdjustmentId adjustmentId();

}

package com.vromero.portfolio.inventory_service.adjustment.domain;

/**
 * Status of an adjustment, the same for all its products.
 */
public enum AdjustmentStatus {

	/** Its units are reserved, waiting for the adjustment to be confirmed or cancelled. */
	PENDING,

	/** Its units entered or left the stocks. */
	CONFIRMED,

	/** It was pending and will not happen: its units are no longer reserved. */
	CANCELLED

}

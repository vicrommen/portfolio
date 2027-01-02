package com.vromero.portfolio.inventory_service.adjustment.domain;

/**
 * Status of an adjustment, the same for all its products.
 */
public enum AdjustmentStatus {

	/** Its units are reserved, waiting for the adjustment to be confirmed or cancelled. */
	PENDING,

	/** Its units entered or left the stocks. */
	CONFIRMED,

	/** It was undone: its units are no longer reserved, or its changes to the stocks were reverted. */
	CANCELLED

}

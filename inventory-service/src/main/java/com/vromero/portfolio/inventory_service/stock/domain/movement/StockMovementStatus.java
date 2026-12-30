package com.vromero.portfolio.inventory_service.stock.domain.movement;

/**
 * Status of a movement of a stock. It is a closed set: a movement cannot be in a status that is not listed
 * here.
 */
public enum StockMovementStatus {

	/** Its units are reserved: they are still in stock, waiting for the movement to be confirmed or cancelled. */
	PENDING,

	/** Its units entered or left the stock. */
	CONFIRMED,

	/** It was pending and will not happen: its units are no longer reserved. */
	CANCELLED

}

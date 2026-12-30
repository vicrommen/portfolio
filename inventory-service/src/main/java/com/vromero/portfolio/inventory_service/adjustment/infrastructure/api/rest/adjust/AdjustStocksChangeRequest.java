package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust;

import java.util.UUID;

/**
 * The change of the stock of a product, in the request that adjusts stocks: positive when units enter,
 * negative when they leave.
 */
public record AdjustStocksChangeRequest(UUID productId, Integer change) {

	/** A change with every part missing. */
	static final AdjustStocksChangeRequest EMPTY = new AdjustStocksChangeRequest(null, null);

}

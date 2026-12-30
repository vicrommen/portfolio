package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;

/**
 * Creates {@link AvailableQuantity} instances for tests.
 */
public final class AvailableQuantityMother {

	private AvailableQuantityMother() {
	}

	/** The given units available, of a stock without reserved ones. */
	public static AvailableQuantity of(int value) {
		return AvailableQuantity.of(QuantityMother.of(value), ReservedQuantityMother.none());
	}

}

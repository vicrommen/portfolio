package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;

/**
 * Creates {@link QuantityChange} instances and change inputs for tests.
 */
public final class QuantityChangeMother {

	private QuantityChangeMother() {
	}

	public static QuantityChange random() {
		return entryOf(5);
	}

	/** The given units enter the stock. */
	public static QuantityChange entryOf(int units) {
		return QuantityChange.of(units);
	}

	/** The given units leave the stock. */
	public static QuantityChange exitOf(int units) {
		return QuantityChange.of(-units);
	}

	/** Every unit of the given quantity leaves the stock. */
	public static QuantityChange exitOfAll(Quantity quantity) {
		return exitOf(quantity.value());
	}

	/** One unit more than the given quantity leaves the stock. */
	public static QuantityChange exitOfMoreThan(Quantity quantity) {
		return exitOf(quantity.value() + 1);
	}

	public static int zero() {
		return 0;
	}

}

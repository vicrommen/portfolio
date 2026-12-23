package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;

/**
 * Creates {@link Quantity} instances and quantity inputs for tests.
 */
public final class QuantityMother {

	private QuantityMother() {
	}

	public static Quantity random() {
		return Quantity.of(3);
	}

	public static Quantity of(int value) {
		return Quantity.of(value);
	}

	public static int zero() {
		return 0;
	}

	public static int negativeValue() {
		return -1;
	}

}

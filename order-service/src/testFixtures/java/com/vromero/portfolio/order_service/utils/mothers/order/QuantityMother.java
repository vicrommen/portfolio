package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.line.Quantity;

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

	public static int minimum() {
		return 1;
	}

	public static int belowMinimum() {
		return 0;
	}

}

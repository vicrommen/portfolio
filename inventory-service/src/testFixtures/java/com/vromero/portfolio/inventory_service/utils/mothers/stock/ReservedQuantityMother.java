package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;

/**
 * Creates {@link ReservedQuantity} instances and reserved quantity inputs for tests.
 */
public final class ReservedQuantityMother {

	private ReservedQuantityMother() {
	}

	public static ReservedQuantity random() {
		return ReservedQuantity.of(2);
	}

	public static ReservedQuantity of(int value) {
		return ReservedQuantity.of(value);
	}

	public static ReservedQuantity none() {
		return ReservedQuantity.zero();
	}

	public static int negativeValue() {
		return -1;
	}

}

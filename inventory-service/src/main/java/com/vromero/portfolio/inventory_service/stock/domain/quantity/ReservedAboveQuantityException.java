package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a stock has more units reserved than in stock.
 */
public class ReservedAboveQuantityException extends InvalidValueException {

	public static final String CODE = "value.reserved-above-quantity";

	public ReservedAboveQuantityException(ReservedQuantity reserved, Quantity quantity) {
		super(CODE, reserved.name(), "must not be above " + quantity.name() + ": " + reserved.value() + " is above "
				+ quantity.value());
	}

}

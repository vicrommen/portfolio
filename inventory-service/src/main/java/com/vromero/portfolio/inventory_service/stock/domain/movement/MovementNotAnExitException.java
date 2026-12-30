package com.vromero.portfolio.inventory_service.stock.domain.movement;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation requires a movement of units that leave the stock, and those of the movement enter.
 */
public class MovementNotAnExitException extends BusinessRuleViolationException {

	public static final String CODE = "stock.movement-not-an-exit";

	public MovementNotAnExitException(QuantityChange change) {
		super(CODE, "movement must have a negative change, but was " + change);
	}

}

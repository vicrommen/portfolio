package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation requires units that leave the stock, and those of the change enter.
 */
public class AdjustmentNotAnExitException extends BusinessRuleViolationException {

	public static final String CODE = "adjustment.not-an-exit";

	public AdjustmentNotAnExitException(QuantityChange change) {
		super(CODE, "adjustment must have a negative change, but was " + change);
	}

}

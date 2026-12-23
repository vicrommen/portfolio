package com.vromero.portfolio.inventory_service.stock.domain.movement;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation is requested with the id of another one that was already applied, with other
 * products or other units.
 */
public class ConflictingMovementException extends BusinessRuleViolationException {

	public static final String CODE = "stock.conflicting-movement";

	public ConflictingMovementException(StockMovementId id) {
		super(CODE, "movement " + id + " was already applied with other products or units");
	}

}

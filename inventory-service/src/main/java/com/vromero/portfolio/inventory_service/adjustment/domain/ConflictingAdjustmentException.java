package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an adjustment is requested with the id of another one that was already applied, with other products
 * or other units. Clients know an adjustment as a movement: its code and message are part of the public contract.
 */
public class ConflictingAdjustmentException extends BusinessRuleViolationException {

	public static final String CODE = "stock.conflicting-movement";

	public ConflictingAdjustmentException(AdjustmentId id) {
		super(CODE, "movement " + id + " was already applied with other products or units");
	}

}

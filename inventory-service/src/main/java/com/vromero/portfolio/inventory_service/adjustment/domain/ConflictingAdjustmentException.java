package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an adjustment is requested with the id of another one that was already applied, with other products
 * or other units.
 */
public class ConflictingAdjustmentException extends BusinessRuleViolationException {

	public static final String CODE = "adjustment.conflicting";

	public ConflictingAdjustmentException(AdjustmentId id) {
		super(CODE, "adjustment " + id + " was already applied with other products or units");
	}

}

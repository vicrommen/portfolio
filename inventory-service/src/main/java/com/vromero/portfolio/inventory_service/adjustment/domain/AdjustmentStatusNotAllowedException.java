package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation requires an adjustment in a status, and it is in another one.
 */
public class AdjustmentStatusNotAllowedException extends BusinessRuleViolationException {

	public static final String CODE = "adjustment.status-not-allowed";

	public AdjustmentStatusNotAllowedException(AdjustmentStatus status, AdjustmentStatus required) {
		super(CODE, "adjustment must be in status " + required + ", but was " + status);
	}

}

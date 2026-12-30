package com.vromero.portfolio.inventory_service.stock.domain.movement;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when a movement is not in the status that an operation requires.
 */
public class MovementStatusNotAllowedException extends BusinessRuleViolationException {

	public static final String CODE = "stock.movement-status-not-allowed";

	private final StockMovementStatus status;

	public MovementStatusNotAllowedException(StockMovementStatus status, StockMovementStatus required) {
		super(CODE, "movement must be in status " + required + ", but was " + status);
		this.status = status;
	}

	/** The status of the movement, which does not allow the operation. */
	public StockMovementStatus status() {
		return status;
	}

}

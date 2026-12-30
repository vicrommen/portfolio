package com.vromero.portfolio.inventory_service.stock.domain.movement;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an operation is not allowed in the status of a movement.
 */
public class MovementStatusNotAllowedException extends BusinessRuleViolationException {

	public static final String CODE = "stock.movement-status-not-allowed";

	private final StockMovementStatus status;

	private MovementStatusNotAllowedException(StockMovementStatus status, String message) {
		super(CODE, message);
		this.status = status;
	}

	/** The status of the movement, which does not allow the operation. */
	public StockMovementStatus status() {
		return status;
	}

	/** The stock cannot be adjusted by the movement: its units have not entered or left. */
	public static MovementStatusNotAllowedException toAdjust(StockMovementStatus status) {
		return new MovementStatusNotAllowedException(status,
				"stock cannot be adjusted by a movement in status " + status);
	}

}

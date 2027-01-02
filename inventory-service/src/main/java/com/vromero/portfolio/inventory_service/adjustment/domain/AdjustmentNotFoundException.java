package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.shared_kernel.domain.NotFoundException;

/**
 * Raised when an operation refers to an adjustment that does not exist.
 */
public class AdjustmentNotFoundException extends NotFoundException {

	public static final String CODE = "adjustment.not-found";

	public AdjustmentNotFoundException(AdjustmentId id) {
		super(CODE, "adjustment " + id + " does not exist");
	}

}

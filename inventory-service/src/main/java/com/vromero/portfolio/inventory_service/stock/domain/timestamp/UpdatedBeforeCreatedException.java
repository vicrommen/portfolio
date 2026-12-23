package com.vromero.portfolio.inventory_service.stock.domain.timestamp;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when the last update of a stock is before its creation.
 */
public class UpdatedBeforeCreatedException extends InvalidValueException {

	public static final String CODE = "value.updated-before-created";

	public UpdatedBeforeCreatedException(UpdatedAt updatedAt, CreatedAt createdAt) {
		super(CODE, updatedAt.name(), "must not be before " + createdAt.name() + ": " + updatedAt.value()
				+ " is before " + createdAt.value());
	}

}

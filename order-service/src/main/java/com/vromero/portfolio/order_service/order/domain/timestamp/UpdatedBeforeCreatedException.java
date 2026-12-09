package com.vromero.portfolio.order_service.order.domain.timestamp;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when the last update of an order is before its creation.
 */
public class UpdatedBeforeCreatedException extends InvalidValueException {

	public static final String CODE = "value.updated-before-created";

	public UpdatedBeforeCreatedException(UpdatedAt updatedAt, CreatedAt createdAt) {
		super(CODE, updatedAt.name(), updatedAt.name() + " must not be before " + createdAt.name() + ": " + updatedAt.value()
				+ " is before " + createdAt.value());
	}

}

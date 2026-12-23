package com.vromero.portfolio.inventory_service.stock.domain.movement;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when a movement is applied to the stock of a product other than its own.
 */
public class MovementOfAnotherProductException extends BusinessRuleViolationException {

	public static final String CODE = "stock.movement-of-another-product";

	public MovementOfAnotherProductException(ProductId stockProductId, ProductId movementProductId) {
		super(CODE, "movement of product " + movementProductId + " cannot be applied to the stock of product "
				+ stockProductId);
	}

}
